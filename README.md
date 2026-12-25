# MathPulse v2.0 ⚡

**MathPulse** é um aplicativo Android nativo de treinamento e aprendizado de cálculo mental em alta velocidade, construído em **Kotlin** e **Jetpack Compose (Material 3)** com foco em **ultrabaixa latência**, didática passo a passo e progressão contínua — da adição básica ao cálculo diferencial e integral resolvível de cabeça.

Todas as questões geradas pelo motor matemático garantem **respostas inteiras exatas** e resolvíveis mentalmente por seres humanos, exibidas com tipografia matemática nativa de alta legibilidade.

📥 **Download direto do APK:** [Baixar MathPulse v2.0 (GitHub Releases)](https://github.com/aurelius-goldroger/MathPulse/releases/latest)

---

## ✨ Novidades do MathPulse v2.0 — Ecossistema de Aprendizado

A versão **2.0.0** transforma o MathPulse em um sistema completo de estudo e velocidade mental, unindo técnica, prática guiada e revisão inteligente de erros:

### 🎓 Academia Mental (21 Aulas Interativas)
- Currículo estruturado com **21 aulas práticas** cobrindo todos os **10 níveis** — dos truques rápidos de adição e subtração até multiplicação mental, potências, raízes quadradas, expressões combinadas, **derivadas de polinômios (`d/dx`)** e **integrais definidas (`∫`)**.
- Cada aula inclui:
  - **Quando usar** e selo de ganho de velocidade;
  - **Exemplo resolvido passo a passo** com destaque das fórmulas mentais;
  - **Armadilhas comuns** a evitar sob pressão de tempo;
  - **Mini-drills interativos** dentro da própria aula para fixar o atalho imediatamente;
  - Rastreamento persistente de aulas concluídas (`completedLessonIds`) e acesso direto em 1 toque pela tela inicial, pela trilha de níveis, durante o jogo ou nos resultados.

### 🧭 Treino Guiado com Dicas e Passo a Passo
- O modo **Treino Guiado (`PRACTICE`)** permite praticar no seu ritmo, **sem cronômetro e sem perda de vidas**, com ferramentas pedagógicas em tempo real:
  - **Botão de Dica (`revealHint`)**: revela a estratégia mental recomendada antes de responder;
  - **Pular e Aprender (`skipAndLearn`)**: abre o cartão educativo com o passo a passo completo da resolução;
  - **Cartão de Aprendizado ao Errar**: ao cometer um erro no modo guiado, o app explica o raciocínio correto, indica a aula correspondente na Academia Mental e permite **tentar novamente** ou **continuar**.

### 📓 Caderno de Erros Persistente & Revisão Espaçada
- Erros e tempos esgotados em qualquer partida são registrados automaticamente no **Caderno de Erros** (`LearningRepository` / `LearningPort`), preservando a fórmula em `MathToken`, a resposta correta, a estratégia mental e o passo a passo.
- **Sistema de Maestria**: problemas errados uma vez exigem **1 acerto** na revisão para serem dominados; problemas recorrentes (`failCount >= 2`) exigem **2 acertos** para graduação definitiva, contabilizados no contador de erros dominados.
- Permite iniciar uma sessão dedicada de **Revisão de Erros (`MISTAKE_REVIEW`)**, treinar um erro específico em 1 toque ou abrir diretamente a aula da Academia relacionada à operação.

### 📊 Análise de Performance Pós-Partida
- A tela de resultados vai além da pontuação final, exibindo **precisão, melhor combo, tempo médio e mais rápido de reação**, histórico detalhado de erros com **estratégia mental e passo a passo**, botão direto para **praticar os erros da sessão**, e atalhos contextuais para as aulas recomendadas da **Academia Mental**.

---

## 🎯 Os 10 Níveis de Dificuldade

A progressão do MathPulse é organizada em **10 níveis**, cada um subdividido em **5 sub-níveis (micro-dificuldade `1..5`)** que ajustam dinamicamente magnitude dos operandos, sinais negativos e complexidade estrutural. Na **Trilha dos 10 Níveis**, cada nível oferece botões lado a lado para **Aprender** (Academia Mental) ou **Jogar** em 1 toque.

| Nível | Título | Badge | Subtítulo | Pontos Base | Operações Principais |
| :---: | :--- | :---: | :--- | :---: | :--- |
| **1** | **Adição Rápida** | `+` | Somas mentais com inteiros | `100` | Adição |
| **2** | **Soma & Subtração** | `±` | Inteiros positivos e negativos | `120` | Adição, Subtração |
| **3** | **Multiplicação** | `×` | Tabuada veloz e produtos ágeis | `150` | Multiplicação |
| **4** | **Divisão Exata** | `÷` | Quocientes inteiros e 4 operações | `180` | Divisão, Multiplicação |
| **5** | **Potenciação** | `xⁿ` | Quadrados, cubos e potências | `220` | Potenciação |
| **6** | **Raiz Quadrada** | `√x` | Raízes exatas e combinações | `250` | Raiz Quadrada |
| **7** | **Expressões** | `( )` | Ordem das operações em alta velocidade | `300` | Expressões Combinadas |
| **8** | **Derivação Simples** | `d/dx` | Derivadas de polinômios em pontos | `360` | Derivação |
| **9** | **Integração Simples** | `∫` | Integrais definidas com resposta exata | `420` | Integração |
| **10** | **Mestre Supremo** | `∞` | Mix adaptativo de todos os desafios | `500` | Todas as Operações |

### ⭐ Sistema de Domínio por Nível (`LevelStats.masteryStars`)
- ⭐ **1 estrela**: mínimo de 5 acertos e 65% de precisão.
- ⭐⭐ **2 estrelas**: mínimo de 15 acertos e 80% de precisão.
- ⭐⭐⭐ **3 estrelas**: mínimo de 30 acertos e 90% de precisão.

---

## 🎮 Modos de Jogo

| Modo | Rótulo Curto | Cronômetro | Vidas | Escalada | Aprendizado Guiado | Descrição |
| :--- | :---: | :--- | :---: | :---: | :---: | :--- |
| **Desafio 10s** (`CHALLENGE_10S`) | `10s` | Por questão (padrão 10s, configurável) | 3 | Automática | Não | 10s por cálculo; a dificuldade sobe conforme seus acertos e combos. |
| **Sprint 60s** (`SPRINT_60S`) | `60s` | Global (60s totais) | Ilimitadas | Automática | Não | Resolva o máximo de cálculos possível em 60 segundos corridos. |
| **Sobrevivência** (`SURVIVAL`) | `3 Vidas` | Por questão (acelera com o combo) | 3 | Automática | Não | 3 vidas; o tempo disponível por questão encurta conforme sua sequência cresce. |
| **Treino Guiado** (`PRACTICE`) | `Guiado` | Sem cronômetro | Ilimitadas | Fixa | Sim | Sem tempo • Dicas, passo a passo, aula relacionada e liberdade para errar. |
| **Revisão de Erros** (`MISTAKE_REVIEW`) | `Erros` | Sem cronômetro | Ilimitadas | Fixa | Sim | Revisão espaçada dos problemas salvos no Caderno de Erros até o domínio total. |

---

## ⚡ Engenharia de Ultrabaixa Latência

O MathPulse foi projetado para eliminar gargalos perceptíveis entre o pensamento do usuário, o toque na tela e o próximo desafio:

1. **Teclado com Detecção no Toque Inicial (*Press-Down Keypad*)**
   - Reage diretamente no **pressionamento inicial** (`pointerInput` / *press-down*) em vez de aguardar `onClick` (*touch-up*), cortando ~60–120 ms de latência por dígito digitado.
2. **Auto-Submit Instantâneo**
   - Com o *auto-submit* habilitado (padrão em `UserPreferences.autoSubmitEnabled`), a resposta é validada e aceita automaticamente no instante em que os dígitos inseridos coincidem com a resposta exata.
3. **Fila de Pré-Geração (*Lookahead Question Queue*)**
   - Os próximos problemas são gerados antecipadamente em fila para que a transição após cada acerto ocorra sem bloqueios na *main thread*.
4. **Cronômetro Monotônico Sem *Drift***
   - O tempo restante e o tempo de reação (`reactionTimeMs`) são medidos com relógio monotônico do sistema (`System.nanoTime()`), garantindo precisão imune a ajustes de relógio do dispositivo.
5. **Áudio Procedural em `SoundPool` e Háptica Desacoplada**
   - Efeitos sonoros sintetizados proceduralmente em memória e reproduzidos via `SoundPool` através da porta `FeedbackPort`, acompanhados de retorno háptico imediato.
6. **Tipografia Matemática Nativa com `@Immutable`**
   - A árvore estruturada `MathToken` (`Text`, `Operator`, `Power`, `SquareRoot`, `Derivative`, `DefiniteIntegral`) renderiza expoentes, raízes, derivadas e integrais definidas nativamente em Jetpack Compose sem WebView, mantendo estabilidade de recomposição.

---

## 🏗️ Arquitetura e Estrutura do Projeto

O aplicativo segue uma arquitetura em camadas leves e desacopladas por portas (`DomainPorts`), facilitando testes unitários determinísticos e evolução contínua:

```text
MathPulse/
├── app/
│   ├── build.gradle.kts                  # Android (versionName 2.0.0, compileSdk 35, minSdk 26)
│   ├── proguard-rules.pro                # Regras R8 para build release
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/mathpulse/app/
│       │   │   ├── MainActivity.kt       # Composição de dependências e ciclo de vida
│       │   │   ├── domain/
│       │   │   │   ├── model/            # Modelos @Immutable (MathModels, GameModels, AcademyModels, MentalMathTips)
│       │   │   │   ├── academy/          # MentalMathAcademy (21 aulas estruturadas com drills)
│       │   │   │   ├── generator/        # Geradores de problemas (Níveis 1..10) + explicações passo a passo
│       │   │   │   └── engine/           # GameSessionController, fila lookahead, timer e DomainPorts
│       │   │   ├── data/                 # PreferencesRepository, StatsRepository e LearningRepository
│       │   │   ├── platform/             # LowLatencyFeedback (SoundPool procedural + háptica)
│       │   │   └── ui/
│       │   │       ├── theme/            # Paletas Obsidian Slate (Escuro) e Warm Paper (Claro)
│       │   │       ├── components/       # FastNumericKeypad, MathFormulaDisplay, TimerBar
│       │   │       ├── navigation/       # MathPulseApp (navegação entre Home, Jogo, Academia, Erros e Resultados)
│       │   │       └── screens/          # Home, LevelSelect, GamePlay, Results, Academy, LessonDetail, MistakeNotebook, Stats, Settings
│       │   └── res/                      # Recursos Android, ícones e strings
│       └── test/                         # Testes unitários (geradores, motor de jogo, academia e persistência)
├── build.gradle.kts                      # Plugins raiz (AGP 8.5.2, Kotlin 2.0.21)
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

### Stack Tecnológica
- **Linguagem**: Kotlin `2.0.21` (JVM Target `17`)
- **UI**: Jetpack Compose (`compose-bom:2024.09.03`) + Material 3 + Material Icons Extended
- **Concorrência**: Kotlin Coroutines (`1.9.0`) & `StateFlow`
- **Compatibilidade**: Android `8.0+` (`minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`)
- **Testes**: JUnit 4 (`4.13.2`) + `kotlinx-coroutines-test` (`1.9.0`)

---

## 🛠️ Como Baixar, Compilar, Testar e Instalar

### Opção 1: Instalar o APK pronto
Baixe a versão mais recente diretamente na aba de Releases do repositório:
- 👉 **[MathPulse v2.0 — Download APK](https://github.com/aurelius-goldroger/MathPulse/releases/latest)**

### Opção 2: Compilar localmente via Gradle

#### Pré-requisitos
- **JDK 17** configurado no ambiente (`JAVA_HOME`).
- **Android SDK 35** instalado (`ANDROID_HOME` ou `sdk.dir` definido em `local.properties`).
- Dispositivo Android com depuração USB ativa ou emulador (para instalação).

#### Comandos Principais

Na raiz do projeto:

```bash
# 1. Executar todos os testes unitários
./gradlew testDebugUnitTest

# 2. Compilar o APK de Debug
./gradlew assembleDebug
# Saída: app/build/outputs/apk/debug/app-debug.apk

# 3. Compilar e instalar diretamente no dispositivo/emulador conectado
./gradlew installDebug

# 4. (Alternativa) Instalar o APK gerado via ADB
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 5. Compilar o APK de Release otimizado (R8 + shrinkResources)
./gradlew assembleRelease
# Saída: app/build/outputs/apk/release/app-release.apk
```

> **Dica:** caso o projeto utilize o Gradle instalado globalmente no ambiente em vez do wrapper, substitua `./gradlew` por `gradle`.
