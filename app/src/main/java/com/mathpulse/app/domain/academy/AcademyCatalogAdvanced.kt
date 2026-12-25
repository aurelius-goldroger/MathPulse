package com.mathpulse.app.domain.academy

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.InteractiveDrillExample
import com.mathpulse.app.domain.model.MentalMathLesson
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.domain.model.TechniqueStep

/**
 * Advanced Mental Math Academy catalog covering Levels 6 through 10:
 * square roots, PEMDAS expressions, polynomial derivatives, definite integrals,
 * and Master-level visual triage.
 *
 * Every worked example and practice drill is constructed with exact integer results
 * solvable mentally without scratch paper.
 */
internal object AcademyCatalogAdvanced {

    val lessons: List<MentalMathLesson> = listOf(
        // =========================================================================
        // LEVEL 6 — RAIZ QUADRADA
        // =========================================================================
        MentalMathLesson(
            id = "sqrt_landmarks_lastdigit",
            level = DifficultyLevel.LEVEL_6_SQUARE_ROOTS,
            operation = OperationType.SQUARE_ROOT,
            title = "Marcos de Quadrados + Filtro do Último Dígito",
            tagline = "Descubra qualquer raiz exata de 3 dígitos em segundos, sem tentativa e erro.",
            speedGainBadge = "3× mais rápido",
            whenToUse = "Sempre que aparecer uma raiz exata acima de 100 (de √121 até √900) que não veio instantaneamente de memória.",
            workedProblem = "√529",
            workedAnswer = "23",
            steps = listOf(
                TechniqueStep(
                    title = "Ancore nos marcos de 5 em 5",
                    detail = "Fixe apenas quatro referências: 10² = 100, 15² = 225, 20² = 400 e 25² = 625. Elas fatiam todas as raízes até 625 em intervalos minúsculos.",
                    highlightFormula = "10²=100 • 15²=225 • 20²=400 • 25²=625"
                ),
                TechniqueStep(
                    title = "Cerque o radicando na faixa exata",
                    detail = "Em √529, observe que 529 fica entre 400 (20²) e 625 (25²). Com um único olhar, você elimina quase todos os inteiros: a raiz só pode ser 21, 22, 23 ou 24.",
                    highlightFormula = "400 < 529 < 625  →  20 < √529 < 25"
                ),
                TechniqueStep(
                    title = "Filtre pela tabela do último dígito",
                    detail = "O dígito final de um quadrado perfeito entrega a terminação da raiz: final 1 → 1 ou 9; final 4 → 2 ou 8; final 5 → 5; final 6 → 4 ou 6; final 9 → 3 ou 7.",
                    highlightFormula = "1→1/9 • 4→2/8 • 5→5 • 6→4/6 • 9→3/7"
                ),
                TechniqueStep(
                    title = "Crave o único candidato restante",
                    detail = "Como 529 termina em 9, a raiz precisa terminar em 3 ou 7. Entre 20 e 25, o único número que termina em 3 ou 7 é 23!",
                    highlightFormula = "Entre 20 e 25, final 3/7  →  √529 = 23"
                )
            ),
            commonPitfall = "Escolher o par errado quando o último dígito dá duas opções (ex.: chutar 12 em vez de 18 para √324). Sempre confira primeiro se o radicando está acima ou abaixo do marco de final 5 (15² = 225 ou 25² = 625).",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "√289",
                    answer = 17,
                    hint = "Entre 15² (225) e 20² (400), termina em 9 → final 3 ou 7 → 17."
                ),
                InteractiveDrillExample(
                    prompt = "√361",
                    answer = 19,
                    hint = "Entre 15² (225) e 20² (400), termina em 1 → final 1 ou 9 → 19."
                ),
                InteractiveDrillExample(
                    prompt = "√576",
                    answer = 24,
                    hint = "Entre 20² (400) e 25² (625), termina em 6 → final 4 ou 6 → 24."
                )
            )
        ),
        MentalMathLesson(
            id = "sqrt_factoring",
            level = DifficultyLevel.LEVEL_6_SQUARE_ROOTS,
            operation = OperationType.SQUARE_ROOT,
            title = "Raízes Grandes por Fatoração de 100",
            tagline = "Corte pares de zeros na raiz e resolva números de 4 dígitos como tabuada básica.",
            speedGainBadge = "Instantâneo",
            whenToUse = "Quando o radicando termina em 00 (como √1600 ou √4900) ou aparece em somas e subtrações de duas raízes.",
            workedProblem = "√1600",
            workedAnswer = "40",
            steps = listOf(
                TechniqueStep(
                    title = "Destaque o fator 100 (par de zeros)",
                    detail = "Todo par de zeros no fim do número representa uma multiplicação por 100. Como √(a × b) = √a × √b, separe o 100 imediatamente.",
                    highlightFormula = "√1600 = √(16 × 100) = √16 × √100"
                ),
                TechniqueStep(
                    title = "Extraia a raiz simples e anexe um zero",
                    detail = "Como √100 = 10, tirar a raiz de um número terminado em 00 equivale a extrair a raiz da parte da frente e devolver apenas um zero.",
                    highlightFormula = "√16 × √100 = 4 × 10 = 40"
                ),
                TechniqueStep(
                    title = "Fatore também por quadrados pequenos (4 ou 9)",
                    detail = "Mesmo sem zeros no final, quebrar em quadrados conhecidos destrava raízes médias: √144 = √(4 × 36) = 2 × 6 = 12.",
                    highlightFormula = "√144 = √4 × √36 = 2 × 6 = 12"
                ),
                TechniqueStep(
                    title = "Em somas de raízes, resolva cada radical separado",
                    detail = "Nunca junte radicandos sob o mesmo sinal de raiz! Extraia cada raiz primeiro e só depois some ou subtraia: √225 + √144 = 15 + 12 = 27.",
                    highlightFormula = "√225 + √144 = 15 + 12 = 27"
                )
            ),
            commonPitfall = "Somar os números dentro da raiz (pensar que √9 + √16 = √25 = 5, quando o correto é 3 + 4 = 7) ou esquecer de cortar os zeros pela metade (responder 400 em √1600).",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "√4900",
                    answer = 70,
                    hint = "Separe o fator 100: √49 × √100 = 7 × 10 = 70."
                ),
                InteractiveDrillExample(
                    prompt = "√6400",
                    answer = 80,
                    hint = "Extraia √64 = 8 e junte um único zero da √100 → 80."
                ),
                InteractiveDrillExample(
                    prompt = "√900 − √144",
                    answer = 18,
                    hint = "Extraia separado: √900 = 3 × 10 = 30 e √144 = 12 → 30 − 12 = 18."
                )
            )
        ),

        // =========================================================================
        // LEVEL 7 — EXPRESSÕES COMBINADAS
        // =========================================================================
        MentalMathLesson(
            id = "comb_pemdas_scan",
            level = DifficultyLevel.LEVEL_7_COMBINED,
            operation = OperationType.COMBINED,
            title = "Varredura PEMDAS em 2 Olhares",
            tagline = "Divida expressões longas em blocos limpos e elimine erros de precedência de vez.",
            speedGainBadge = "2 olhares",
            whenToUse = "Em qualquer expressão mista combinando +, −, ×, ÷, potências, raízes ou parênteses.",
            workedProblem = "√144 + 2⁴ − 5 × 3",
            workedAnswer = "13",
            steps = listOf(
                TechniqueStep(
                    title = "1º olhar: fatiar nos sinais livres de + e −",
                    detail = "Enxergue sinais de + e − fora de parênteses como paredes que separam blocos independentes. Em √144 + 2⁴ − 5 × 3, existem três blocos: [√144], [+ 2⁴] e [− 5 × 3].",
                    highlightFormula = "[√144]  +  [2⁴]  −  [5 × 3]"
                ),
                TechniqueStep(
                    title = "Resolva parênteses, potências e raízes",
                    detail = "Dentro de cada bloco, ataque primeiro parênteses, depois potências e raízes. Rapidamente √144 vira 12 e 2⁴ vira 16.",
                    highlightFormula = "√144 = 12   •   2⁴ = 16"
                ),
                TechniqueStep(
                    title = "Colapse cada bloco de × e ÷",
                    detail = "Em seguida, conclua multiplicações e divisões da esquerda para a direita. O bloco 5 × 3 vira 15, deixando apenas inteiros puros.",
                    highlightFormula = "5 × 3 = 15  →  12 + 16 − 15"
                ),
                TechniqueStep(
                    title = "2º olhar: some e subtraia os blocos limpos",
                    detail = "Agora una os resultados finais — se notar um par fácil como 16 − 15 = 1, feche ainda mais rápido: 12 + 1 = 13!",
                    highlightFormula = "12 + 16 − 15 = 12 + 1 = 13"
                )
            ),
            commonPitfall = "Calcular estritamente da esquerda para a direita ignorando a precedência (ex.: fazer 6 + 4 × 3 = 10 × 3 = 30 em vez de 6 + 12 = 18). Lembre: + e − livres ficam sempre para o 2º olhar.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "8 + 6 × 4",
                    answer = 32,
                    hint = "1º olhar no bloco de produto: 6 × 4 = 24. 2º olhar: 8 + 24 = 32."
                ),
                InteractiveDrillExample(
                    prompt = "√81 + 3² × 2",
                    answer = 27,
                    hint = "Bloco 1: √81 = 9. Bloco 2: 3² = 9 e 9 × 2 = 18. Soma: 9 + 18 = 27."
                ),
                InteractiveDrillExample(
                    prompt = "2⁵ − 7 × 6",
                    answer = -10,
                    hint = "Bloco 1: 2⁵ = 32. Bloco 2: 7 × 6 = 42. 2º olhar: 32 − 42 = −10."
                )
            )
        ),
        MentalMathLesson(
            id = "comb_factor_common",
            level = DifficultyLevel.LEVEL_7_COMBINED,
            operation = OperationType.COMBINED,
            title = "Agrupamento e Fator Comum Mental",
            tagline = "Converta produtos repetidos ou parênteses divididos em contas redondas instantâneas.",
            speedGainBadge = "2× mais rápido",
            whenToUse = "Quando dois produtos compartilham o mesmo fator (ex.: 7 × 13 + 7 × 7) ou há uma expressão entre parênteses dividida por um divisor exato.",
            workedProblem = "7 × 13 + 7 × 7",
            workedAnswer = "140",
            steps = listOf(
                TechniqueStep(
                    title = "Detecte o fator repetido antes de multiplicar",
                    detail = "Em vez de calcular duas multiplicações separadas e carregar vai-um, procure um número repetido nos dois blocos. Aqui o 7 aparece em ambos.",
                    highlightFormula = "a × b + a × c = a × (b + c)"
                ),
                TechniqueStep(
                    title = "Agrupe os parceiros em uma dezena limpa",
                    detail = "Some (ou subtraia) os outros dois fatores dentro de um parêntese mental. Em 7 × (13 + 7), os parceiros fecham exatamente 20!",
                    highlightFormula = "7 × (13 + 7) = 7 × 20"
                ),
                TechniqueStep(
                    title = "Faça uma única multiplicação leve",
                    detail = "Multiplicar por um múltiplo de 10 dispensa esforço: 7 × 20 = 140 sai muito mais rápido e seguro do que 91 + 49.",
                    highlightFormula = "7 × 20 = 140"
                ),
                TechniqueStep(
                    title = "Em parênteses divididos, feche o numerador inteiro",
                    detail = "No padrão (3² + 7) ÷ 4, compacte tudo o que está dentro dos parênteses primeiro (9 + 7 = 16) e só então divida de uma vez: 16 ÷ 4 = 4.",
                    highlightFormula = "(3² + 7) ÷ 4 = 16 ÷ 4 = 4"
                )
            ),
            commonPitfall = "Multiplicar o fator comum duas vezes (fazer 7 × 7 × 20) ou tentar dividir apenas um termo de dentro do parêntese em vez da soma completa.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "6 × 14 + 6 × 6",
                    answer = 120,
                    hint = "Fator comum 6: 6 × (14 + 6) = 6 × 20 = 120."
                ),
                InteractiveDrillExample(
                    prompt = "(4² + 8) ÷ 6",
                    answer = 4,
                    hint = "Feche os parênteses primeiro: 4² = 16 → 16 + 8 = 24 → 24 ÷ 6 = 4."
                ),
                InteractiveDrillExample(
                    prompt = "9 × 17 − 9 × 7",
                    answer = 90,
                    hint = "Coloque o 9 em evidência: 9 × (17 − 7) = 9 × 10 = 90."
                )
            )
        ),

        // =========================================================================
        // LEVEL 8 — DERIVAÇÃO SIMPLES
        // =========================================================================
        MentalMathLesson(
            id = "deriv_power_rule",
            level = DifficultyLevel.LEVEL_8_DERIVATIVES,
            operation = OperationType.DERIVATIVE,
            title = "Regra do Tombo Instantânea",
            tagline = "Derive polinômios de cabeça em 1 segundo: derrube o expoente multiplicando e tire 1.",
            speedGainBadge = "Regra-chave",
            whenToUse = "Em toda derivada polinomial d/dx (a·xⁿ + bx + c), tanto para derivadas diretas quanto avaliadas em um ponto x.",
            workedProblem = "d/dx (3x² + 5x − 9) em x = 2",
            workedAnswer = "17",
            steps = listOf(
                TechniqueStep(
                    title = "Aplique o tombo na potência",
                    detail = "Em a·xⁿ, o expoente n cai multiplicando o coeficiente a, e o novo expoente perde 1. Assim, em 3x², o 2 tomba sobre o 3 virando 6x¹ = 6x.",
                    highlightFormula = "d/dx (a·xⁿ) = (n·a)·xⁿ⁻¹  →  3x² vira 6x"
                ),
                TechniqueStep(
                    title = "Dispare os 2 reflexos: bx → b e constante → 0",
                    detail = "Qualquer termo linear bx simplesmente perde o x (5x vira 5) e qualquer constante isolada desaparece completamente (−9 vira 0).",
                    highlightFormula = "d/dx (5x) = 5   •   d/dx (−9) = 0"
                ),
                TechniqueStep(
                    title = "Monte a derivada simplificada f'(x)",
                    detail = "Unindo os termos derivados, você obtém uma expressão bem mais enxuta: f'(x) = 6x + 5.",
                    highlightFormula = "f'(x) = 6x + 5"
                ),
                TechniqueStep(
                    title = "Substitua o ponto x por último",
                    detail = "Só depois de derivar, troque x por 2: 6(2) + 5 = 12 + 5 = 17.",
                    highlightFormula = "f'(2) = 6(2) + 5 = 12 + 5 = 17"
                )
            ),
            commonPitfall = "Substituir o valor de x antes de derivar (transformando tudo em uma constante cuja derivada seria 0) ou esquecer de zerar a constante solta (−9) no resultado.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "d/dx (7x − 11)",
                    answer = 7,
                    hint = "Termo linear 7x vira 7 e a constante −11 zera → 7."
                ),
                InteractiveDrillExample(
                    prompt = "d/dx (4x²) em x = 3",
                    answer = 24,
                    hint = "Tombo: 2 × 4 = 8 → f'(x) = 8x. Em x = 3: 8 × 3 = 24."
                ),
                InteractiveDrillExample(
                    prompt = "d/dx (2x² + 3x − 8) em x = 4",
                    answer = 19,
                    hint = "f'(x) = 4x + 3 (o −8 zera). Em x = 4: 4 × 4 + 3 = 16 + 3 = 19."
                )
            )
        ),
        MentalMathLesson(
            id = "deriv_eval_mental",
            level = DifficultyLevel.LEVEL_8_DERIVATIVES,
            operation = OperationType.DERIVATIVE,
            title = "Derivação + Substituição Direta (Cúbicas e Negativos)",
            tagline = "Derive e já avalie cada termo no ato para nunca lotar sua memória de trabalho.",
            speedGainBadge = "Zero rascunho",
            whenToUse = "Em derivadas cúbicas ou de vários termos (ax³ + bx² + cx), especialmente quando o ponto x é negativo.",
            workedProblem = "d/dx (2x³ − 4x) em x = 2",
            workedAnswer = "20",
            steps = listOf(
                TechniqueStep(
                    title = "Deixe x e x² prontos antes de olhar os termos",
                    detail = "Para x = 2, já ancore x² = 4 na cabeça. Se x for negativo (ex.: x = −1), lembre o sinal no ato: potência par fica positiva ((−1)² = +1) e potência ímpar preserva o menos.",
                    highlightFormula = "x = 2  →  x² = 4   |   (−a)² = +a²"
                ),
                TechniqueStep(
                    title = "Derive e avalie o 1º termo imediatamente",
                    detail = "Não tente guardar a expressão inteira f'(x)! No termo 2x³, o tombo dá 6x²; trocando x² por 4 na hora, você já fecha um único número: 6·4 = 24.",
                    highlightFormula = "2x³ → 6x² → 6·2² = 24"
                ),
                TechniqueStep(
                    title = "Some o próximo termo direto no acumulador",
                    detail = "O termo −4x deriva para −4 (constante, nem usa x!). Acumule no resultado anterior: 24 − 4 = 20 e pronto.",
                    highlightFormula = "−4x → −4   ⇒   24 − 4 = 20"
                ),
                TechniqueStep(
                    title = "Use os atalhos de x = 0 e x = 1",
                    detail = "Em x = 0, tudo com x zera e sobra só o coeficiente de x¹. Em x = 1, basta somar os coeficientes depois de tombar cada termo!",
                    highlightFormula = "x = 1  ⇒  some os coeficientes de f'(x)"
                )
            ),
            commonPitfall = "Errar o sinal ao elevar x negativo ao quadrado (calcular (−1)² como −1 em vez de +1) ou esquecer de reduzir o grau de x³ para x² durante a substituição.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "d/dx (x³ + 5x) em x = 3",
                    answer = 32,
                    hint = "Termo 1: 3x² em x = 3 → 3 × 9 = 27. Termo 2: +5. Soma: 27 + 5 = 32."
                ),
                InteractiveDrillExample(
                    prompt = "d/dx (x³ − 3x²) em x = −1",
                    answer = 9,
                    hint = "Termo 1: 3·(−1)² = 3. Termo 2: −6·(−1) = +6. Soma: 3 + 6 = 9."
                ),
                InteractiveDrillExample(
                    prompt = "d/dx (x³ − 6x) em x = −1",
                    answer = -3,
                    hint = "Termo 1: 3·(−1)² = 3. Termo 2: −6. Acumulado: 3 − 6 = −3."
                )
            )
        ),

        // =========================================================================
        // LEVEL 9 — INTEGRAÇÃO SIMPLES
        // =========================================================================
        MentalMathLesson(
            id = "integ_antideriv_rule",
            level = DifficultyLevel.LEVEL_9_INTEGRALS,
            operation = OperationType.INTEGRAL,
            title = "Antiderivada Relâmpago (Sobe 1 e Divide)",
            tagline = "Memorize os 4 moldes mentais da integração e transforme integrais em potências diretas.",
            speedGainBadge = "4 moldes",
            whenToUse = "Em toda integral definida polinomial ∫ₐᵇ f(x) dx para descobrir a antiderivada F(x) em fração de segundo.",
            workedProblem = "∫₀² 3x² dx",
            workedAnswer = "8",
            steps = listOf(
                TechniqueStep(
                    title = "Inverta o tombo: suba 1 no expoente e divida",
                    detail = "Integrar é desfazer a derivada: some 1 ao expoente n e divida o coeficiente por esse novo expoente (n + 1).",
                    highlightFormula = "∫ a·xⁿ dx = (a / (n + 1))·xⁿ⁺¹"
                ),
                TechniqueStep(
                    title = "Memorize os 4 moldes instantâneos",
                    detail = "No cálculo mental exato, os coeficientes cancelam perfeitamente com o novo expoente. Bata o olho e converta direto: constante ganha x, 2kx vira kx², 3kx² vira kx³ e 4kx³ vira kx⁴.",
                    highlightFormula = "k→kx • 2kx→kx² • 3kx²→kx³ • 4kx³→kx⁴"
                ),
                TechniqueStep(
                    title = "Aplique o molde em ∫₀² 3x² dx",
                    detail = "Pelo molde 3kx² → kx³ (com k = 1), o 3 cancela com o novo expoente 3 e a antiderivada limpa é F(x) = x³.",
                    highlightFormula = "∫ 3x² dx = x³"
                ),
                TechniqueStep(
                    title = "Substitua os limites [F(b) − F(a)]",
                    detail = "Avalie primeiro no limite de cima (2) e subtraia no de baixo (0): [x³]₀² = 2³ − 0³ = 8 − 0 = 8.",
                    highlightFormula = "[x³]₀² = 2³ − 0³ = 8 − 0 = 8"
                )
            ),
            commonPitfall = "Confundir integral com derivada e multiplicar pelo expoente em vez de subir e dividir (ex.: trocar 3x² por 6x em vez de x³). Checagem rápida: derive mentalmente sua F(x) para confirmar se volta ao integrando!",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "∫₀³ 2x dx",
                    answer = 9,
                    hint = "Molde 2x → x². Avaliando nos limites: [x²]₀³ = 3² − 0² = 9."
                ),
                InteractiveDrillExample(
                    prompt = "∫₀² 4x³ dx",
                    answer = 16,
                    hint = "Molde 4x³ → x⁴. Avaliando: [x⁴]₀² = 2⁴ − 0⁴ = 16."
                ),
                InteractiveDrillExample(
                    prompt = "∫₀² (6x² + 2x) dx",
                    answer = 20,
                    hint = "Antiderivada: 6x² → 2x³ e 2x → x². Em x = 2: 2·8 + 4 = 16 + 4 = 20."
                )
            )
        ),
        MentalMathLesson(
            id = "integ_ftc_shortcuts",
            level = DifficultyLevel.LEVEL_9_INTEGRALS,
            operation = OperationType.INTEGRAL,
            title = "Teorema Fundamental e Atalho dos Limites",
            tagline = "Acelere F(b) − F(a) com retângulos instantâneos, zeragem no 0 e diferença de quadrados.",
            speedGainBadge = "3× mais rápido",
            whenToUse = "Quando a integral envolve constantes puras, limite inferior diferente de zero ou limites negativos.",
            workedProblem = "∫₁³ 2x dx",
            workedAnswer = "8",
            steps = listOf(
                TechniqueStep(
                    title = "Constante pura = área de retângulo",
                    detail = "Quando f(x) = k é constante, nem monte F(x): multiplique a altura k pela largura (b − a). Ex.: ∫₂⁶ 5 dx = 5 × (6 − 2) = 20.",
                    highlightFormula = "∫ₐᵇ k dx = k · (b − a)"
                ),
                TechniqueStep(
                    title = "Limite inferior 0 zera a subtração",
                    detail = "Em polinômios sem termo constante, F(0) é sempre 0. Quando o limite de baixo for 0, calcule apenas F(b) e economize metade da conta.",
                    highlightFormula = "a = 0  ⇒  [F(x)]₀ᵇ = F(b)"
                ),
                TechniqueStep(
                    title = "Use diferença de quadrados para limites não-nulos",
                    detail = "Em ∫₁³ 2x dx, temos [x²]₁³ = 3² − 1² = 9 − 1 = 8. Para limites maiores, a fatoração b² − a² = (b − a)(b + a) evita quadrados pesados!",
                    highlightFormula = "[x²]₁³ = 3² − 1² = (3 − 1)(3 + 1) = 8"
                ),
                TechniqueStep(
                    title = "Proteja o sinal com limites negativos",
                    detail = "No Teorema Fundamental sempre subtraímos F(a). Se F(a) for negativo, o menos da fórmula inverte o sinal: F(b) − (−k) = F(b) + k.",
                    highlightFormula = "F(b) − (−k) = F(b) + k"
                )
            ),
            commonPitfall = "Somar F(b) + F(a) por distração em vez de subtrair, ou esquecer que menos com menos vira mais quando o limite inferior produz F(a) negativo (ex.: em ∫₋₁¹ 3x² dx, 1³ − (−1)³ = 1 + 1 = 2, não 0).",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "∫₂⁷ 4 dx",
                    answer = 20,
                    hint = "Atalho do retângulo: altura 4 × largura (7 − 2) = 4 × 5 = 20."
                ),
                InteractiveDrillExample(
                    prompt = "∫₂⁴ 2x dx",
                    answer = 12,
                    hint = "[x²]₂⁴ = 4² − 2² = 16 − 4 = 12 (ou (4 − 2)(4 + 2) = 2 × 6 = 12)."
                ),
                InteractiveDrillExample(
                    prompt = "∫₋₁² 3x² dx",
                    answer = 9,
                    hint = "[x³]₋₁² = 2³ − (−1)³ = 8 − (−1) = 8 + 1 = 9."
                )
            )
        ),

        // =========================================================================
        // LEVEL 10 — MESTRE SUPREMO
        // =========================================================================
        MentalMathLesson(
            id = "master_visual_triage",
            level = DifficultyLevel.LEVEL_10_MASTER,
            operation = OperationType.COMBINED,
            title = "Triagem Visual em 0,5s e Checagem de Ordem",
            tagline = "Classifique qualquer conta no primeiro meio segundo, dispare o atalho certo e blinde o resultado.",
            speedGainBadge = "Modo Mestre",
            whenToUse = "No Nível 10 (Mestre Supremo) e em sprints mistos, quando o tipo de problema alterna a cada rodada.",
            workedProblem = "d/dx (x⁴) em x = 2",
            workedAnswer = "32",
            steps = listOf(
                TechniqueStep(
                    title = "Identifique o símbolo-âncora em 0,5s",
                    detail = "Antes de ler os números, bata o olho no operador dominante: ∫ (sobe e divide), d/dx (tomba e tira 1), √ (marcos + último dígito), xⁿ (potência âncora) ou +/− mistos (varredura PEMDAS).",
                    highlightFormula = "∫ → sobe  •  d/dx → tombo  •  √ → marco"
                ),
                TechniqueStep(
                    title = "Dispare o motor certo sem hesitar",
                    detail = "Em d/dx (x⁴) em x = 2, a triagem escolhe na hora a Regra do Tombo: x⁴ vira 4x³. Como 2³ = 8, basta multiplicar 4 × 8 = 32.",
                    highlightFormula = "d/dx (x⁴) = 4x³  →  4·8 = 32"
                ),
                TechniqueStep(
                    title = "Valide sinal e ordem de grandeza",
                    detail = "No instante anterior a digitar, pergunte em reflexo: o resultado deve ser positivo ou negativo? Dezenas ou centenas? Em 4 × 8, sabemos que é positivo e perto de 30.",
                    highlightFormula = "Sinal (+)  •  Grandeza (~30)"
                ),
                TechniqueStep(
                    title = "Passe pelo filtro de paridade",
                    detail = "Par × qualquer inteiro sempre dá par; ímpar × ímpar sempre dá ímpar; par ± ímpar dá ímpar. Em 4 × 8, qualquer resposta ímpar seria bloqueada imediatamente!",
                    highlightFormula = "4 (par) × 8 (par) = 32 (par ✓)"
                )
            ),
            commonPitfall = "Trocar a regra da derivada pela da integral sob pressão do cronômetro (baixar o expoente em uma ∫ ou subir em um d/dx). Reservar 0,3s para ler o símbolo-âncora antes de calcular evita quase todos esses deslizes.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "d/dx (x⁴ − 5x) em x = 2",
                    answer = 27,
                    hint = "Triagem d/dx → 4x³ − 5. Em x = 2: 4·8 − 5 = 32 − 5 = 27 (par − ímpar = ímpar ✓)."
                ),
                InteractiveDrillExample(
                    prompt = "∫₀³ (2x + 4) dx",
                    answer = 21,
                    hint = "Triagem ∫ → [x² + 4x]₀³. Limite 0 zera → 3² + 4·3 = 9 + 12 = 21."
                ),
                InteractiveDrillExample(
                    prompt = "√625 − 3 × 2³",
                    answer = 1,
                    hint = "Triagem PEMDAS + √: bloco 1 = √625 = 25; bloco 2 = 3 × 8 = 24 → 25 − 24 = 1."
                )
            )
        )
    )
}
