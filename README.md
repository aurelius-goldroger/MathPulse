# MathPulse ⚡

**MathPulse** é um aplicativo Android nativo de treinamento de cálculo mental em alta velocidade, construído em **Kotlin** e **Jetpack Compose (Material 3)** com foco em **ultrabaixa latência**, precisão matemática absoluta e progressão contínua — da aritmética básica ao cálculo diferencial e integral resolvível de cabeça.

Todas as questões geradas pelo motor matemático garantem **respostas inteiras exatas** e resolvíveis mentalmente por seres humanos, exibidas com tipografia matemática nativa de alta legibilidade.

---

## 🎯 Os 10 Níveis de Dificuldade

A progressão do MathPulse é organizada em **10 níveis**, cada um subdividido em **5 sub-níveis (micro-dificuldade `1..5`)** que ajustam dinamicamente magnitude dos operandos, sinais negativos e complexidade estrutural.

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

### ⭐ Sistema de Domínio e Dicas Mentais
- **Estrelas de Domínio por Nível (`LevelStats.masteryStars`)**:
  - ⭐ **1 estrela**: mínimo de 5 acertos e 65% de precisão.
  - ⭐⭐ **2 estrelas**: mínimo de 15 acertos e 80% de precisão.
  - ⭐⭐⭐ **3 estrelas**: mínimo de 30 acertos e 90% de precisão.
- **Guia de Estratégias Mentais (`MentalMathTips`)**: dicas curtas e acionáveis em português para todos os 10 níveis — incluindo soma da esquerda para a direita, subtração por arredondamento, distributiva, âncoras de potências de 2, marcos de quadrados perfeitos, regra da potência `d/dx(axⁿ) = n·a·xⁿ⁻¹` e atalho do Teorema Fundamental do Cálculo `[F(b) − F(a)]`.

---

## 🎮 Os 4 Modos de Jogo

| Modo | Rótulo Curto | Cronômetro | Vidas | Escalada de Nível | Descrição |
| :--- | :---: | :--- | :---: | :---: | :--- |
| **Desafio 10s** (`CHALLENGE_10S`) | `10s` | Por questão (padrão 10s, configurável) | 3 | Automática | 10s por cálculo; a dificuldade sobe conforme seus acertos e combos. |
| **Sprint 60s** (`SPRINT_60S`) | `60s` | Global (60s totais) | Ilimitadas | Automática | Resolva o máximo de cálculos possível em 60 segundos corridos. |
| **Sobrevivência** (`SURVIVAL`) | `3 Vidas` | Por questão (acelera com o combo) | 3 | Automática | 3 vidas; o tempo disponível por questão encurta conforme sua sequência cresce. |
| **Treino Livre** (`PRACTICE`) | `Livre` | Sem cronômetro | Ilimitadas | Fixa | Foco total no nível escolhido para praticar técnicas mentais sem pressão de tempo. |

---

## ⚡ Engenharia de Ultrabaixa Latência

O MathPulse foi projetado para eliminar gargalos perceptíveis entre o pensamento do usuário, o toque na tela e o próximo desafio:

1. **Teclado com Detecção no Toque Inicial (*Press-Down Keypad*)**
   - Em vez de aguardar o evento tradicional `onClick` (disparado apenas no *touch-up*), o teclado numérico customizado reage diretamente no **pressionamento inicial** (`pointerInput` / *press-down*), cortando ~60–120 ms de latência por dígito digitado.
2. **Auto-Submit Instantâneo**
   - Com o *auto-submit* habilitado (padrão em `UserPreferences.autoSubmitEnabled`), a resposta é validada e aceita automaticamente no instante em que os dígitos inseridos coincidem com a resposta exata — eliminando um toque extra a cada problema (pode ser alternado nas configurações).
3. **Fila de Pré-Geração (*Lookahead Question Queue*)**
   - Os próximos problemas são gerados antecipadamente em fila para que a transição após cada acerto ocorra em tempo praticamente zero (`0 ms` de bloqueio na *main thread*), sem travamentos ou quedas de quadros.
4. **Cronômetro Monotônico Sem *Drift***
   - O tempo restante e o tempo de reação (`reactionTimeMs`) são medidos com relógio monotônico do sistema, garantindo contagem precisa imune a mudanças de fuso/horário do aparelho e sem acúmulo de erro em *ticks* de corrotinas.
5. **Áudio Procedural em `SoundPool` e Háptica Desacoplada**
   - Os efeitos sonoros de toque, acerto (com progressão tonal por *streak*), erro, tempo esgotado e subida de nível são sintetizados proceduralmente em memória e reproduzidos via `SoundPool` de baixa latência através da porta `FeedbackPort`, acompanhados de retorno háptico imediato.
6. **Tipografia Matemática Nativa com `@Immutable`**
   - A árvore estruturada `MathToken` (`Text`, `Operator`, `Power`, `SquareRoot`, `Derivative`, `DefiniteIntegral`) renderiza expoentes, raízes, derivadas e integrais definidas nativamente em Jetpack Compose sem WebView, mantendo estabilidade de recomposição com modelos `@Immutable`.

---

## 🏗️ Arquitetura e Estrutura do Projeto

O aplicativo segue uma arquitetura em camadas leves e desacopladas por portas (`DomainPorts`), facilitando testes unitários determinísticos e manutenção:

```text
MathPulse/
├── app/
│   ├── build.gradle.kts                  # Configuração Android (compileSdk 35, minSdk 26, Compose BOM)
│   ├── proguard-rules.pro                # Regras R8 para build release
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/mathpulse/app/
│       │   │   ├── domain/
│       │   │   │   ├── model/            # Modelos @Immutable (MathModels, GameModels, MentalMathTips)
│       │   │   │   ├── generator/        # Contratos e geradores de problemas (Níveis 1..10)
│       │   │   │   └── engine/           # Motor de jogo, pontuação, fila lookahead e DomainPorts
│       │   │   ├── data/                 # Persistência local de preferências e estatísticas
│       │   │   ├── feedback/             # SoundPool procedural e háptica (FeedbackPort)
│       │   │   └── ui/
│       │   │       ├── theme/            # Paleta, tipografia e temas Claro/Escuro/Sistema
│       │   │       ├── components/       # Teclado press-down, renderizador MathToken, HUD
│       │   │       └── screens/          # Home, Jogo, Resumo da Sessão, Estatísticas e Configurações
│       │   └── res/                      # Recursos Android, ícones e strings
│       └── test/                         # Testes unitários (geradores, motor de jogo e regras)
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

## 🛠️ Como Compilar, Testar e Instalar (Gradle)

### Pré-requisitos
- **JDK 17** configurado no ambiente (`JAVA_HOME`).
- **Android SDK 35** instalado (`ANDROID_HOME` ou `sdk.dir` definido em `local.properties`).
- Dispositivo Android com depuração USB ativa ou emulador (para instalação).

### Comandos Principais

Na raiz do projeto (`/home/antigravity/MathPulse`):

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
# Saída: app/build/outputs/apk/release/app-release-unsigned.apk
```

> **Dica:** caso o projeto utilize o Gradle instalado globalmente no ambiente em vez do wrapper, substitua `./gradlew` por `gradle`.
