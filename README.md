# Receitas Fácil

Aplicativo Android para compartilhar, consultar e avaliar receitas culinárias.
Projeto final de Desenvolvimento Mobile — autores: **Caike e Ryan**.

**Tecnologias:** Kotlin · Jetpack Compose · Material Design 3 · Navigation Compose · Supabase (Auth, Postgres, Storage) · StateFlow · MVVM

O layout é inspirado na referência enviada: amarelo vibrante (`#FFD83D`), cards de receita arredondados com
pílulas de tempo/nota, categorias em círculos, cápsulas de informação na tela de detalhes e barra
inferior em que o item ativo vira uma pílula amarela.

---

## 1. Configurar o Supabase

1. Crie um projeto em <https://supabase.com>.
2. Abra **SQL Editor → New query**, cole todo o conteúdo de [`supabase/schema.sql`](supabase/schema.sql) e execute (**Run**).
   O script cria as 8 tabelas do modelo do PDF (`usuarios`, `categorias`, `subcategorias`, `receitas`,
   `ingredientes`, `preparo`, `avaliacoes`, `favoritos`), insere as categorias e subcategorias iniciais,
   cria o perfil do usuário automaticamente no cadastro (trigger), ativa as políticas de segurança (RLS)
   e cria o bucket público `receitas` para as fotos.
3. Em **Authentication → Providers → Email**, para testar mais rápido, desative **Confirm email**
   (se ficar ativado, o app avisa que é preciso confirmar o e-mail antes do primeiro login).
4. Em **Project Settings → API**, copie a **Project URL** e a chave **anon public**.

## 2. Configurar o app

Copie `local.properties.example` para `local.properties` (na raiz do projeto) e preencha:

```properties
SUPABASE_URL=https://SEU-PROJETO.supabase.co
SUPABASE_ANON_KEY=SUA-CHAVE-ANON-PUBLIC
```

O arquivo `local.properties` está no `.gitignore`; as chaves entram no app via `BuildConfig`.
(Se o Android Studio já criou um `local.properties` com `sdk.dir`, basta acrescentar as duas linhas.)

## 3. Executar

1. Abra a pasta `ReceitasFacil` no **Android Studio** (Ladybug 2024.2 ou mais novo) e aguarde o *Gradle Sync*
   (JDK 17; o Gradle 8.9 é baixado automaticamente).
2. Rode em um emulador ou celular com Android 7.0+ (API 24).
3. Crie uma conta na aba **Cadastrar**, publique uma receita e teste favoritos e avaliações.

---

## Estrutura (MVVM)

```
app/src/main/java/com/receitasfacil/app/
├── MainActivity.kt / ReceitasFacilApp.kt / AppContainer.kt   # entrada e injeção simples do cliente Supabase
├── data/
│   ├── model/Models.kt                                        # modelos + DTOs (kotlinx.serialization)
│   └── repository/                                            # AuthRepository, RecipeRepository, ProfileRepository
├── util/                                                      # tratamento de erros, compressão de imagem
└── ui/
    ├── theme/            Theme.kt (Material 3, paleta amarela)
    ├── components/       cards, botões, campos, barra inferior, estados (carregando/vazio/erro)
    ├── navigation/       Routes + NavHost, SessionViewModel (sessão do Supabase Auth)
    ├── auth/             Tela 1 – Entrar | Cadastrar
    ├── home/             Tela 2 – Categorias, subcategorias, populares e busca
    ├── recipelist/       Tela 3 – Receitas da subcategoria (e "Minhas receitas")
    ├── detail/           Tela 4 – Detalhes, checklists, favoritar e avaliar
    ├── publish/          Tela 5 – Publicar e editar receita
    ├── favorites/        Tela 6 – Favoritos
    └── profile/          Tela 7 – Perfil
```

Cada tela tem uma `*Screen` (Compose, apenas UI) e um `*ViewModel` que expõe um `StateFlow<UiState>`.
Os ViewModels falam apenas com os repositórios; só os repositórios conhecem o Supabase.

## Requisitos do PDF → onde estão

| Requisito | Implementação |
|---|---|
| RF01 / RF02 cadastro e login | `AuthViewModel`, `AuthRepository` (Supabase Auth) |
| RF03 / RF04 / RF05 categorias, subcategorias, receitas da subcategoria | `HomeScreen`, `RecipeListScreen` |
| RF06 / RF07 / RF08 cadastrar, editar e excluir receitas próprias | `PublishViewModel`, `DetailScreen` (botões visíveis só ao autor) + RLS no banco |
| RF09 / RF10 favoritar e remover | `DetailViewModel`, `FavoritesViewModel` |
| RF11 / RF12 nota de 1 a 5 e comentário | `RatingDialog` em `DetailScreen`; uma avaliação por usuário/receita (editável) |
| RF13 / RF14 checklists de ingredientes e preparo | `DetailScreen` (estado mantido no `DetailViewModel`) |
| RF15 detalhes completos | `DetailScreen` |
| RNF01 Material 3 · RNF02 Navigation Compose | `Theme.kt` · `AppNavigation.kt` |
| RNF03 Supabase · RNF10 dados protegidos por autenticação | Auth + políticas RLS em `schema.sql` |
| RNF04 MVVM · RNF05 StateFlow | todos os `*ViewModel` |
| RNF06 feedback de carregamento · RNF08 listas vazias | `LoadingBox`, `EmptyState` em todas as telas |
| RNF07 tratamento de erros da API | `apiCall` + `friendlyMessage()` (mensagens em português, botão "Tentar novamente") |
| RNF09 validação de formulários | `AuthViewModel.validar()`, `PublishViewModel.validar()` |

## Observações

- **"Entrar com Google"** aparece como *opcional* no PDF e **não** foi implementado (exige configurar OAuth no Google Cloud).
- A **foto da receita** é opcional na publicação; sem foto o card mostra um ícone de prato.
- Além do pedido: busca por nome na Home (com *debounce*), foto de perfil e a lista "Minhas receitas" no Perfil.
- Nota média e quantidade de avaliações são calculadas no app a partir da tabela `avaliacoes`.
- Esta pasta não inclui `gradlew`; o Android Studio usa o `gradle/wrapper/gradle-wrapper.properties` para baixar o Gradle.
  Se quiser gerar o wrapper pela linha de comando: `gradle wrapper --gradle-version 8.9`.
