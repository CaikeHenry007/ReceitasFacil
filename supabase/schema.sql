-- =====================================================================
-- RECEITAS FÁCIL - Schema do Supabase
-- Execute no Supabase: SQL Editor > New query > cole tudo > Run
-- =====================================================================

-- ---------- TABELAS ----------

create table if not exists public.usuarios (
    id uuid primary key references auth.users (id) on delete cascade,
    nome text not null default '',
    email text not null default '',
    foto_perfil text
);

create table if not exists public.categorias (
    id uuid primary key default gen_random_uuid(),
    nome text not null unique
);

create table if not exists public.subcategorias (
    id uuid primary key default gen_random_uuid(),
    categoria_id uuid not null references public.categorias (id) on delete cascade,
    nome text not null,
    unique (categoria_id, nome)
);

create table if not exists public.receitas (
    id uuid primary key default gen_random_uuid(),
    titulo text not null,
    descricao text,
    categoria_id uuid not null references public.categorias (id),
    subcategoria_id uuid not null references public.subcategorias (id),
    tempo_preparo integer not null check (tempo_preparo > 0),
    porcoes integer not null check (porcoes > 0),
    imagem text,
    usuario_id uuid not null default auth.uid(),
    created_at timestamptz not null default now(),
    constraint receitas_usuario_id_fkey
        foreign key (usuario_id) references public.usuarios (id) on delete cascade
);

create table if not exists public.ingredientes (
    id uuid primary key default gen_random_uuid(),
    receita_id uuid not null references public.receitas (id) on delete cascade,
    descricao text not null,
    ordem integer not null default 0 -- mantém a ordem digitada pelo autor
);

create table if not exists public.preparo (
    id uuid primary key default gen_random_uuid(),
    receita_id uuid not null references public.receitas (id) on delete cascade,
    etapa text not null,
    ordem integer not null default 0
);

create table if not exists public.avaliacoes (
    id uuid primary key default gen_random_uuid(),
    usuario_id uuid not null default auth.uid(),
    receita_id uuid not null references public.receitas (id) on delete cascade,
    nota integer not null check (nota between 1 and 5),
    comentario text,
    created_at timestamptz not null default now(),
    constraint avaliacoes_usuario_id_fkey
        foreign key (usuario_id) references public.usuarios (id) on delete cascade,
    unique (usuario_id, receita_id) -- 1 avaliação por usuário/receita
);

create table if not exists public.favoritos (
    id uuid primary key default gen_random_uuid(),
    usuario_id uuid not null default auth.uid(),
    receita_id uuid not null references public.receitas (id) on delete cascade,
    created_at timestamptz not null default now(),
    constraint favoritos_usuario_id_fkey
        foreign key (usuario_id) references public.usuarios (id) on delete cascade,
    unique (usuario_id, receita_id)
);

create index if not exists idx_receitas_subcategoria on public.receitas (subcategoria_id);
create index if not exists idx_receitas_usuario on public.receitas (usuario_id);
create index if not exists idx_avaliacoes_receita on public.avaliacoes (receita_id);
create index if not exists idx_favoritos_usuario on public.favoritos (usuario_id);

-- ---------- REGISTROS INICIAIS ----------

insert into public.categorias (nome) values ('Doces'), ('Salgadas')
on conflict (nome) do nothing;

insert into public.subcategorias (categoria_id, nome)
select c.id, v.sub
from (values
    ('Doces', 'Bolos'),
    ('Doces', 'Tortas'),
    ('Doces', 'Pudins'),
    ('Doces', 'Mousses'),
    ('Doces', 'Brigadeiros'),
    ('Salgadas', 'Massas'),
    ('Salgadas', 'Lanches'),
    ('Salgadas', 'Carnes'),
    ('Salgadas', 'Saladas'),
    ('Salgadas', 'Sopas')
) as v (cat, sub)
join public.categorias c on c.nome = v.cat
on conflict (categoria_id, nome) do nothing;

-- ---------- CRIA O PERFIL AUTOMATICAMENTE NO CADASTRO ----------
-- O app envia o "nome" em raw_user_meta_data no signUp.

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.usuarios (id, nome, email)
    values (
        new.id,
        coalesce(nullif(new.raw_user_meta_data ->> 'nome', ''), split_part(coalesce(new.email, ''), '@', 1)),
        coalesce(new.email, '')
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- ---------- SEGURANÇA (ROW LEVEL SECURITY) ----------

alter table public.usuarios enable row level security;
alter table public.categorias enable row level security;
alter table public.subcategorias enable row level security;
alter table public.receitas enable row level security;
alter table public.ingredientes enable row level security;
alter table public.preparo enable row level security;
alter table public.avaliacoes enable row level security;
alter table public.favoritos enable row level security;

-- usuarios: todos logados leem (nome do autor); cada um edita o próprio
create policy "usuarios_select" on public.usuarios for select to authenticated using (true);
create policy "usuarios_update" on public.usuarios for update to authenticated
    using (id = auth.uid()) with check (id = auth.uid());

-- categorias / subcategorias: somente leitura
create policy "categorias_select" on public.categorias for select to authenticated using (true);
create policy "subcategorias_select" on public.subcategorias for select to authenticated using (true);

-- receitas: leitura geral; escrita somente do dono
create policy "receitas_select" on public.receitas for select to authenticated using (true);
create policy "receitas_insert" on public.receitas for insert to authenticated
    with check (usuario_id = auth.uid());
create policy "receitas_update" on public.receitas for update to authenticated
    using (usuario_id = auth.uid()) with check (usuario_id = auth.uid());
create policy "receitas_delete" on public.receitas for delete to authenticated
    using (usuario_id = auth.uid());

-- ingredientes e preparo: leitura geral; escrita somente do dono da receita
create policy "ingredientes_select" on public.ingredientes for select to authenticated using (true);
create policy "ingredientes_write" on public.ingredientes for all to authenticated
    using (exists (select 1 from public.receitas r where r.id = receita_id and r.usuario_id = auth.uid()))
    with check (exists (select 1 from public.receitas r where r.id = receita_id and r.usuario_id = auth.uid()));

create policy "preparo_select" on public.preparo for select to authenticated using (true);
create policy "preparo_write" on public.preparo for all to authenticated
    using (exists (select 1 from public.receitas r where r.id = receita_id and r.usuario_id = auth.uid()))
    with check (exists (select 1 from public.receitas r where r.id = receita_id and r.usuario_id = auth.uid()));

-- avaliacoes: leitura geral; cada usuário gerencia as próprias
create policy "avaliacoes_select" on public.avaliacoes for select to authenticated using (true);
create policy "avaliacoes_insert" on public.avaliacoes for insert to authenticated
    with check (usuario_id = auth.uid());
create policy "avaliacoes_update" on public.avaliacoes for update to authenticated
    using (usuario_id = auth.uid()) with check (usuario_id = auth.uid());
create policy "avaliacoes_delete" on public.avaliacoes for delete to authenticated
    using (usuario_id = auth.uid());

-- favoritos: totalmente privados
create policy "favoritos_select" on public.favoritos for select to authenticated using (usuario_id = auth.uid());
create policy "favoritos_insert" on public.favoritos for insert to authenticated
    with check (usuario_id = auth.uid());
create policy "favoritos_delete" on public.favoritos for delete to authenticated
    using (usuario_id = auth.uid());

-- ---------- STORAGE (FOTOS DAS RECEITAS) ----------
-- Bucket público para leitura; upload somente dentro da pasta do próprio usuário.

insert into storage.buckets (id, name, public)
values ('receitas', 'receitas', true)
on conflict (id) do nothing;

create policy "receitas_img_read" on storage.objects for select
    using (bucket_id = 'receitas');
create policy "receitas_img_insert" on storage.objects for insert to authenticated
    with check (bucket_id = 'receitas' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "receitas_img_delete" on storage.objects for delete to authenticated
    using (bucket_id = 'receitas' and (storage.foldername(name))[1] = auth.uid()::text);
