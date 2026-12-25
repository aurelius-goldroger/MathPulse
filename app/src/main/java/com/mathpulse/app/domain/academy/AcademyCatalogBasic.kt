package com.mathpulse.app.domain.academy

import com.mathpulse.app.domain.model.DifficultyLevel
import com.mathpulse.app.domain.model.InteractiveDrillExample
import com.mathpulse.app.domain.model.MentalMathLesson
import com.mathpulse.app.domain.model.OperationType
import com.mathpulse.app.domain.model.TechniqueStep

/**
 * Curated Mental Math Academy catalog covering Levels 1 through 5:
 * Addition, Subtraction, Multiplication, Division, and Exponents.
 */
internal object AcademyCatalogBasic {

    val lessons: List<MentalMathLesson> = listOf(
        // ---------------------------------------------------------------------
        // LEVEL 1 — ADDITION
        // ---------------------------------------------------------------------
        MentalMathLesson(
            id = "add_left_to_right",
            level = DifficultyLevel.LEVEL_1_ADDITION,
            operation = OperationType.ADDITION,
            title = "Soma da Esquerda para a Direita",
            tagline = "Some dezenas primeiro e elimine o \"vai um\" da sua memória de trabalho",
            speedGainBadge = "2× mais rápido",
            whenToUse = "Em qualquer soma de dois ou três dígitos, principalmente quando as unidades passam de 10 e exigiriam carregar o \"vai um\".",
            workedProblem = "67 + 48",
            workedAnswer = "115",
            steps = listOf(
                TechniqueStep(
                    title = "Separe dezenas e unidades",
                    detail = "Em vez de começar pelas unidades como no papel, quebre mentalmente os dois números em blocos grandes e pequenos.",
                    highlightFormula = "67 + 48 = (60 + 40) + (7 + 8)"
                ),
                TechniqueStep(
                    title = "Some as dezenas primeiro",
                    detail = "Junte as partes maiores logo de cara para fixar a ordem de grandeza da resposta em um único número limpo.",
                    highlightFormula = "60 + 40 = 100"
                ),
                TechniqueStep(
                    title = "Some as unidades isoladamente",
                    detail = "Agora calcule apenas a soma das unidades, sem se preocupar em carregar dígitos para a coluna ao lado.",
                    highlightFormula = "7 + 8 = 15"
                ),
                TechniqueStep(
                    title = "Junte os dois resultados",
                    detail = "Adicione o bloco das unidades ao total parcial das dezenas para fechar o resultado sem esforço.",
                    highlightFormula = "100 + 15 = 115"
                )
            ),
            commonPitfall = "Tentar imitar o método escolar (da direita para a esquerda) de cabeça obriga você a segurar o dígito das unidades, o \"vai um\" e a soma das dezenas ao mesmo tempo — a memória de curto prazo sobrecarrega e faz você trocar algarismos.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "58 + 36",
                    answer = 94,
                    hint = "Some dezenas (50 + 30 = 80) e unidades (8 + 6 = 14); depois faça 80 + 14.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "79 + 65",
                    answer = 144,
                    hint = "Faça 70 + 60 = 130 e 9 + 5 = 14 → 130 + 14.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "146 + 87",
                    answer = 233,
                    hint = "Junte 140 + 80 = 220 e some as unidades 6 + 7 = 13 → 220 + 13.",
                    allowsNegative = false
                )
            )
        ),
        MentalMathLesson(
            id = "add_compensation",
            level = DifficultyLevel.LEVEL_1_ADDITION,
            operation = OperationType.ADDITION,
            title = "Compensação e Arredondamento",
            tagline = "Transfira poucas unidades de uma parcela para transformar a outra em dezena redonda",
            speedGainBadge = "−50% esforço",
            whenToUse = "Sempre que uma das parcelas terminar em 7, 8 ou 9 (ou 97, 98, 99), ficando a apenas 1, 2 ou 3 unidades de uma dezena ou centena exata.",
            workedProblem = "48 + 37",
            workedAnswer = "85",
            steps = listOf(
                TechniqueStep(
                    title = "Localize a parcela quase redonda",
                    detail = "Escolha o número mais próximo de uma dezena cheia. Aqui, 48 precisa apenas de +2 para virar 50.",
                    highlightFormula = "48 + 2 = 50"
                ),
                TechniqueStep(
                    title = "Compense retirando da outra parcela",
                    detail = "Para manter o valor total idêntico, tire exatamente 2 de 37. A soma vira uma conta imediata.",
                    highlightFormula = "48 + 37 → (48 + 2) + (37 − 2) = 50 + 35"
                ),
                TechniqueStep(
                    title = "Feche a soma limpa",
                    detail = "Somar uma dezena redonda não gera carregamento: basta somar as dezenas e conservar a unidade.",
                    highlightFormula = "50 + 35 = 85"
                )
            ),
            commonPitfall = "Somar +2 para arredondar uma parcela e esquecer de subtrair −2 da outra (ou somar +2 nas duas!). Pense em uma gangorra: o que você coloca de um lado precisa sair do outro.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "59 + 46",
                    answer = 105,
                    hint = "Passe 1 do 46 para o 59: 60 + 45.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "78 + 64",
                    answer = 142,
                    hint = "Transfira 2 do 64 para o 78: 80 + 62.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "197 + 86",
                    answer = 283,
                    hint = "Empreste 3 do 86 para o 197 virar 200: 200 + 83.",
                    allowsNegative = false
                )
            )
        ),

        // ---------------------------------------------------------------------
        // LEVEL 2 — SUBTRACTION
        // ---------------------------------------------------------------------
        MentalMathLesson(
            id = "sub_rounding",
            level = DifficultyLevel.LEVEL_2_SUBTRACTION,
            operation = OperationType.SUBTRACTION,
            title = "Arredondar o Subtraendo",
            tagline = "Subtraia uma dezena redonda e devolva a diferença sem nunca pedir emprestado",
            speedGainBadge = "Zero empréstimo",
            whenToUse = "Quando o número que você está subtraindo termina em 7, 8 ou 9 — sobretudo se a unidade dele for maior que a do primeiro número.",
            workedProblem = "83 − 29",
            workedAnswer = "54",
            steps = listOf(
                TechniqueStep(
                    title = "Arredonde o subtraendo para cima",
                    detail = "Troque 29 por 30 para eliminar o dígito difícil. Tenha consciência de que você vai tirar 1 unidade a mais do que deveria.",
                    highlightFormula = "29 → 30  (+1 retirado a mais)"
                ),
                TechniqueStep(
                    title = "Subtraia a dezena exata",
                    detail = "Retire 30 de 83 de forma instantânea: somente as dezenas mudam e a unidade 3 permanece igual.",
                    highlightFormula = "83 − 30 = 53"
                ),
                TechniqueStep(
                    title = "Devolva o excesso somando",
                    detail = "Como você subtraiu 1 unidade a mais para facilitar, devolva +1 ao resultado parcial.",
                    highlightFormula = "53 + 1 = 54"
                )
            ),
            commonPitfall = "Subtrair o ajuste no final em vez de somar (fazendo 53 − 1 = 52). Pense no troco: se você tirou demais de propósito para deixar a conta redonda, precisa devolver esse excesso somando.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "74 − 39",
                    answer = 35,
                    hint = "Subtraia 40 (74 − 40 = 34) e devolva +1.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "92 − 48",
                    answer = 44,
                    hint = "Faça 92 − 50 = 42 e devolva +2 que tirou a mais.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "135 − 67",
                    answer = 68,
                    hint = "Arredonde 67 para 70: 135 − 70 = 65, depois some +3.",
                    allowsNegative = false
                )
            )
        ),
        MentalMathLesson(
            id = "sub_count_up",
            level = DifficultyLevel.LEVEL_2_SUBTRACTION,
            operation = OperationType.SUBTRACTION,
            title = "Ponte na Dezena (Contagem para Cima)",
            tagline = "Converta subtrações travadas em dois saltos simples de adição até o alvo",
            speedGainBadge = "Mais precisão",
            whenToUse = "Quando os números estão próximos ou a unidade do subtraendo é maior que a do minuendo — exatamente como caixas experientes calculam troco.",
            workedProblem = "72 − 47",
            workedAnswer = "25",
            steps = listOf(
                TechniqueStep(
                    title = "Enxergue a subtração como distância",
                    detail = "Em vez de tirar 47 de 72, pergunte: \"quanto falta para sair de 47 e chegar em 72?\"",
                    highlightFormula = "47 + ? = 72"
                ),
                TechniqueStep(
                    title = "Salte até a próxima dezena redonda",
                    detail = "Use o 50 como ponte intermediária: de 47 até 50 faltam exatamente 3.",
                    highlightFormula = "47 → 50  (+3)"
                ),
                TechniqueStep(
                    title = "Salte da ponte até o número final",
                    detail = "Agora meça o salto da dezena redonda 50 até o destino 72 — conta direta e limpa.",
                    highlightFormula = "50 → 72  (+22)"
                ),
                TechniqueStep(
                    title = "Some os dois saltos",
                    detail = "Junte o primeiro salto ao segundo para encontrar a distância exata entre os números.",
                    highlightFormula = "3 + 22 = 25"
                )
            ),
            commonPitfall = "Errar o complemento até a dezena (por exemplo, achar que de 47 para 50 faltam 4 em vez de 3). Automatize os pares que fecham 10: (1,9), (2,8), (3,7), (4,6) e (5,5).",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "64 − 37",
                    answer = 27,
                    hint = "Salte de 37 até 40 (+3) e de 40 até 64 (+24) → 3 + 24.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "104 − 68",
                    answer = 36,
                    hint = "Use 70 como ponte: 68 → 70 (+2) e 70 → 104 (+34) → 2 + 34.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "121 − 86",
                    answer = 35,
                    hint = "De 86 até 90 (+4) e de 90 até 121 (+31) → 4 + 31.",
                    allowsNegative = false
                )
            )
        ),
        MentalMathLesson(
            id = "sub_negatives",
            level = DifficultyLevel.LEVEL_2_SUBTRACTION,
            operation = OperationType.SUBTRACTION,
            title = "Subtração com Resultado Negativo",
            tagline = "Inverta a conta para subtrair naturalmente e aplique o sinal negativo no final",
            speedGainBadge = "Zero travamento",
            whenToUse = "Sempre que o número subtraído for maior do que o número inicial (a − b com b > a).",
            workedProblem = "18 − 31",
            workedAnswer = "−13",
            steps = listOf(
                TechniqueStep(
                    title = "Reserve o sinal negativo primeiro",
                    detail = "Como 31 é maior que 18, a resposta será negativa com certeza. Guarde o sinal \"−\" e inverta a ordem.",
                    highlightFormula = "18 − 31 = −(31 − 18)"
                ),
                TechniqueStep(
                    title = "Calcule a diferença positiva normalmente",
                    detail = "Resolva 31 − 18 usando ponte na dezena: 18 → 20 (+2) e 20 → 31 (+11).",
                    highlightFormula = "31 − 18 = 2 + 11 = 13"
                ),
                TechniqueStep(
                    title = "Reaplique o sinal guardado",
                    detail = "Coloque o sinal \"−\" na frente do módulo obtido para finalizar com segurança.",
                    highlightFormula = "−(13) = −13"
                )
            ),
            commonPitfall = "Subtrair dígito por dígito \"do maior menos o menor\" em cada coluna (fazendo 3 − 1 = 2 e 8 − 1 = 7, chegando em −27 em vez de −13). Sempre inverta o número inteiro primeiro: a − b = −(b − a).",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "14 − 29",
                    answer = -15,
                    hint = "Inverta e negue: −(29 − 14). Salte 14 → 20 (+6) e 20 → 29 (+9), depois coloque o sinal negativo.",
                    allowsNegative = true
                ),
                InteractiveDrillExample(
                    prompt = "27 − 52",
                    answer = -25,
                    hint = "Calcule −(52 − 27): de 27 até 30 (+3) e de 30 até 52 (+22), depois aplique o sinal negativo.",
                    allowsNegative = true
                ),
                InteractiveDrillExample(
                    prompt = "43 − 81",
                    answer = -38,
                    hint = "Faça −(81 − 43): primeiro 81 − 40 = 41, depois subtraia 3 e aplique o sinal negativo.",
                    allowsNegative = true
                )
            )
        ),

        // ---------------------------------------------------------------------
        // LEVEL 3 — MULTIPLICATION
        // ---------------------------------------------------------------------
        MentalMathLesson(
            id = "mul_distributive",
            level = DifficultyLevel.LEVEL_3_MULTIPLICATION,
            operation = OperationType.MULTIPLICATION,
            title = "Distributiva da Esquerda para a Direita",
            tagline = "Quebre números de dois dígitos em dezena + unidade e multiplique sem papel",
            speedGainBadge = "3× mais ágil",
            whenToUse = "Em qualquer multiplicação de 2 dígitos por 1 dígito (ou 3 por 1) quando não houver um atalho especial evidente.",
            workedProblem = "17 × 6",
            workedAnswer = "102",
            steps = listOf(
                TechniqueStep(
                    title = "Decomponha o fator maior",
                    detail = "Separe 17 em dezena redonda e unidade: 10 + 7. A propriedade distributiva permite multiplicar cada parte por 6.",
                    highlightFormula = "17 × 6 = (10 + 7) × 6"
                ),
                TechniqueStep(
                    title = "Multiplique a dezena primeiro",
                    detail = "Calcule primeiro o bloco maior para ancorar o valor principal na sua memória.",
                    highlightFormula = "10 × 6 = 60"
                ),
                TechniqueStep(
                    title = "Multiplique a unidade",
                    detail = "Agora multiplique apenas o dígito das unidades usando a tabuada simples.",
                    highlightFormula = "7 × 6 = 42"
                ),
                TechniqueStep(
                    title = "Some os produtos parciais",
                    detail = "Junte os dois resultados parciais da esquerda para a direita para obter o produto final.",
                    highlightFormula = "60 + 42 = 102"
                )
            ),
            commonPitfall = "Esquecer o zero da dezena e calcular (1 × 6) + (7 × 6) = 48, ou perder o primeiro produto parcial enquanto lembra a tabuada. Repita mentalmente o primeiro parcial (\"sessenta...\") antes de atacar a unidade.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "24 × 7",
                    answer = 168,
                    hint = "Quebre em (20 × 7) + (4 × 7) = 140 + 28.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "38 × 6",
                    answer = 228,
                    hint = "30 × 6 = 180 e 8 × 6 = 48 → 180 + 48.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "46 × 8",
                    answer = 368,
                    hint = "40 × 8 = 320 e 6 × 8 = 48 → 320 + 48.",
                    allowsNegative = false
                )
            )
        ),
        MentalMathLesson(
            id = "mul_double_halve",
            level = DifficultyLevel.LEVEL_3_MULTIPLICATION,
            operation = OperationType.MULTIPLICATION,
            title = "Dobrar e Dividir por 2",
            tagline = "Rebalanceie um fator par com um fator terminado em 5 para gerar contas instantâneas",
            speedGainBadge = "Cálculo instantâneo",
            whenToUse = "Sempre que um fator terminar em 5 (15, 25, 35, 45) e o outro for par — ou quando reduzir um fator par pela metade simplifica o produto para 1 dígito.",
            workedProblem = "15 × 14",
            workedAnswer = "210",
            steps = listOf(
                TechniqueStep(
                    title = "Escolha quem dobra e quem divide",
                    detail = "Multiplicar um fator por 2 e dividir o outro por 2 mantém o produto exatamente igual. Dobre o fator terminado em 5 para criar um zero!",
                    highlightFormula = "15 × 14 = (15 × 2) × (14 ÷ 2)"
                ),
                TechniqueStep(
                    title = "Substitua pelo par equivalente",
                    detail = "O dobro de 15 é 30 e a metade de 14 é 7. Um produto de 2×2 dígitos encolheu para tabuada direta.",
                    highlightFormula = "30 × 7"
                ),
                TechniqueStep(
                    title = "Multiplique com o zero no final",
                    detail = "Faça 3 × 7 = 21 e recoloque o zero no fim.",
                    highlightFormula = "30 × 7 = 210"
                )
            ),
            commonPitfall = "Dobrar os dois fatores ou dividir os dois por 2 sem perceber, multiplicando ou dividindo a resposta por 4. O truque exige ações opostas: ×2 de um lado obriga ÷2 do outro.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "15 × 18",
                    answer = 270,
                    hint = "Dobre 15 → 30 e pegue metade de 18 → 9. Agora faça 30 × 9.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "35 × 12",
                    answer = 420,
                    hint = "Dobre 35 → 70 e divida 12 por 2 → 6. Faça 70 × 6.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "45 × 16",
                    answer = 720,
                    hint = "Dobre 45 → 90 e pegue metade de 16 → 8. Faça 90 × 8.",
                    allowsNegative = false
                )
            )
        ),
        MentalMathLesson(
            id = "mul_shortcuts",
            level = DifficultyLevel.LEVEL_3_MULTIPLICATION,
            operation = OperationType.MULTIPLICATION,
            title = "Atalhos Relâmpago (×11, ×25, ×9 e ×19)",
            tagline = "Quatro padrões clássicos que resolvem multiplicações pesadas em menos de 2 segundos",
            speedGainBadge = "4× velocidade",
            whenToUse = "Sempre que um dos fatores for 9, 11, 19, 25 ou qualquer número terminado em 9 (como 29 ou 39).",
            workedProblem = "25 × 16",
            workedAnswer = "400",
            steps = listOf(
                TechniqueStep(
                    title = "Atalho do ×25: divida por 4 e multiplique por 100",
                    detail = "Como 25 = 100 ÷ 4, basta dividir o outro fator por 4 (duas metades) e acrescentar dois zeros.",
                    highlightFormula = "25 × 16 = 100 × (16 ÷ 4) = 100 × 4 = 400"
                ),
                TechniqueStep(
                    title = "Atalho do ×11: abra os dígitos e some no meio",
                    detail = "Para multiplicar um número de 2 dígitos por 11, escreva a soma dos dígitos entre eles (se passar de 9, suba +1 para o dígito da esquerda).",
                    highlightFormula = "43 × 11 → 4 | (4 + 3) | 3 = 473"
                ),
                TechniqueStep(
                    title = "Atalho do ×9 e ×19: use a dezena e desconte 1×",
                    detail = "Troque 9 por (10 − 1) e 19 por (20 − 1): multiplique pela dezena redonda e subtraia uma vez o outro fator.",
                    highlightFormula = "19 × 6 = 20 × 6 − 6 = 120 − 6 = 114"
                ),
                TechniqueStep(
                    title = "Generalize para ×29, ×39 e afins",
                    detail = "Qualquer fator terminado em 9 segue a mesma regra: arredonde para a próxima dezena, multiplique e tire uma vez o outro fator.",
                    highlightFormula = "29 × 7 = 30 × 7 − 7 = 210 − 7 = 203"
                )
            ),
            commonPitfall = "No ×11, esquecer de carregar +1 quando os dígitos somam 10 ou mais (em 58 × 11, 5 + 8 = 13, então o 5 vira 6 e o resultado é 638, nunca 5138). E no ×19 ou ×29, subtrair apenas 1 em vez de subtrair o outro fator inteiro.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "25 × 24",
                    answer = 600,
                    hint = "Troque ×25 por (÷4 e ×100): 24 ÷ 4 = 6 → 6 × 100.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "35 × 11",
                    answer = 385,
                    hint = "Abra os dígitos 3 e 5 e coloque a soma (3 + 5 = 8) no meio.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "19 × 8",
                    answer = 152,
                    hint = "Faça 20 × 8 = 160 e subtraia uma vez o 8: 160 − 8.",
                    allowsNegative = false
                )
            )
        ),

        // ---------------------------------------------------------------------
        // LEVEL 4 — DIVISION
        // ---------------------------------------------------------------------
        MentalMathLesson(
            id = "div_chunking",
            level = DifficultyLevel.LEVEL_4_DIVISION,
            operation = OperationType.DIVISION,
            title = "Decomposição em Blocos Amigáveis",
            tagline = "Fatie o dividendo em múltiplos redondos do divisor e some os quocientes parciais",
            speedGainBadge = "Sem chave no papel",
            whenToUse = "Em qualquer divisão exata de 2 ou 3 dígitos em que o dividendo ultrapassa a tabuada até 10 do divisor.",
            workedProblem = "144 ÷ 6",
            workedAnswer = "24",
            steps = listOf(
                TechniqueStep(
                    title = "Encontre um grande bloco redondo do divisor",
                    detail = "Procure um múltiplo de 10×, 20× ou 30× do divisor que chegue perto de 144 sem passar. Aqui, 6 × 20 = 120 encaixa perfeitamente.",
                    highlightFormula = "6 × 20 = 120"
                ),
                TechniqueStep(
                    title = "Quebre o dividendo em dois blocos",
                    detail = "Subtraia o bloco escolhido de 144 para revelar o pedaço restante, que será fácil de dividir.",
                    highlightFormula = "144 = 120 + 24"
                ),
                TechniqueStep(
                    title = "Divida cada bloco separadamente",
                    detail = "Com os dois blocos amigáveis, cada divisão vira tabuada imediata.",
                    highlightFormula = "120 ÷ 6 = 20   e   24 ÷ 6 = 4"
                ),
                TechniqueStep(
                    title = "Some os quocientes parciais",
                    detail = "Combine os resultados dos blocos para obter o quociente completo.",
                    highlightFormula = "20 + 4 = 24"
                )
            ),
            commonPitfall = "Escolher blocos pequenos demais (por exemplo, tirar 60 de cada vez) e perder a conta de quantos blocos somou, ou errar a subtração para encontrar o resto do segundo bloco.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "161 ÷ 7",
                    answer = 23,
                    hint = "Quebre 161 em 140 + 21: 140 ÷ 7 = 20 e 21 ÷ 7 = 3 → 20 + 3.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "234 ÷ 9",
                    answer = 26,
                    hint = "Separe 234 em 180 + 54: 180 ÷ 9 = 20 e 54 ÷ 9 = 6 → 20 + 6.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "288 ÷ 8",
                    answer = 36,
                    hint = "Use o bloco 240 (8 × 30): 240 ÷ 8 = 30 e sobra 48 ÷ 8 = 6 → 30 + 6.",
                    allowsNegative = false
                )
            )
        ),
        MentalMathLesson(
            id = "div_halving_shortcuts",
            level = DifficultyLevel.LEVEL_4_DIVISION,
            operation = OperationType.DIVISION,
            title = "Metades Sucessivas e Atalho do ÷5 / ÷25",
            tagline = "Divida por 4 ou 8 cortando ao meio — e transforme ÷5 e ÷25 em multiplicações simples",
            speedGainBadge = "3× mais fluido",
            whenToUse = "Sempre que o divisor for 4, 8, 5 ou 25 (ou quando dividendo e divisor forem pares e puderem ser cortados ao meio juntos).",
            workedProblem = "168 ÷ 8",
            workedAnswer = "21",
            steps = listOf(
                TechniqueStep(
                    title = "Troque ÷4 e ÷8 por metades em cadeia",
                    detail = "Dividir por 4 é tirar metade duas vezes (÷2, ÷2). Dividir por 8 é tirar metade três vezes seguidas.",
                    highlightFormula = "÷8  ≡  ÷2 → ÷2 → ÷2"
                ),
                TechniqueStep(
                    title = "Aplique as três metades rapidamente",
                    detail = "Corte 168 ao meio três vezes em sequência até chegar ao quociente limpo.",
                    highlightFormula = "168 → 84 → 42 → 21"
                ),
                TechniqueStep(
                    title = "Atalho do ÷5: dobre e divida por 10",
                    detail = "Como dividir por 5 equivale a multiplicar por 2/10, basta dobrar o número e cortar o zero final.",
                    highlightFormula = "135 ÷ 5 = (135 × 2) ÷ 10 = 270 ÷ 10 = 27"
                ),
                TechniqueStep(
                    title = "Atalho do ÷25: multiplique por 4 e divida por 100",
                    detail = "Como 100 ÷ 25 = 4, dobre o número duas vezes (×4) e corte dois zeros no final.",
                    highlightFormula = "350 ÷ 25 = (350 × 4) ÷ 100 = 1400 ÷ 100 = 14"
                )
            ),
            commonPitfall = "Perder a contagem de quantas metades já tirou ao dividir por 8 (parar na segunda metade e responder 42 em vez de 21). Marque mentalmente o ritmo \"1, 2, 3\" enquanto corta o número.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "192 ÷ 8",
                    answer = 24,
                    hint = "Tire metade 3 vezes seguidas: 192 → 96 → 48 → ?",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "145 ÷ 5",
                    answer = 29,
                    hint = "Dobre 145 para 290 e divida por 10 (corte o zero).",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "450 ÷ 25",
                    answer = 18,
                    hint = "Multiplique 450 por 4 (900 → 1800) e divida por 100 (corte dois zeros).",
                    allowsNegative = false
                )
            )
        ),

        // ---------------------------------------------------------------------
        // LEVEL 5 — EXPONENTS
        // ---------------------------------------------------------------------
        MentalMathLesson(
            id = "pow_anchors_fives",
            level = DifficultyLevel.LEVEL_5_EXPONENTS,
            operation = OperationType.EXPONENT,
            title = "Âncoras de Potências de 2 e Quadrados Terminados em 5",
            tagline = "Salte a partir de marcos fixos de 2ⁿ e eleve qualquer número terminado em 5 ao quadrado em 1 segundo",
            speedGainBadge = "Instantâneo",
            whenToUse = "Ao calcular potências de 2 (de 2⁵ até 2¹⁰) ou o quadrado de qualquer número terminado em 5 (15², 25², 35², ..., 95²).",
            workedProblem = "35²",
            workedAnswer = "1225",
            steps = listOf(
                TechniqueStep(
                    title = "Isole a parte anterior ao 5",
                    detail = "Para elevar ao quadrado qualquer inteiro terminado em 5, separe o número que vem antes do dígito 5. Em 35², a dezena é 3.",
                    highlightFormula = "35² → n = 3"
                ),
                TechniqueStep(
                    title = "Multiplique n pelo seu sucessor (n + 1)",
                    detail = "Faça a dezena vezes o próximo inteiro. Esse produto gera exatamente os dígitos iniciais da resposta.",
                    highlightFormula = "3 × (3 + 1) = 3 × 4 = 12"
                ),
                TechniqueStep(
                    title = "Anexe 25 no final",
                    detail = "Todo quadrado terminado em 5 sempre acaba em 25. Junte 12 com 25! Da mesma forma, 15² = 1×2 | 25 = 225.",
                    highlightFormula = "35² = 12 | 25 = 1225"
                ),
                TechniqueStep(
                    title = "Use âncoras nas potências de 2",
                    detail = "Em vez de dobrar desde 2¹, grave três marcos fixos: 2⁵ = 32, 2⁸ = 256 e 2¹⁰ = 1024. Qualquer outra potência fica a 1 ou 2 saltos da âncora mais próxima.",
                    highlightFormula = "2⁵ = 32  •  2⁸ = 256  •  2¹⁰ = 1024"
                )
            ),
            commonPitfall = "No quadrado terminado em 5, multiplicar n × n em vez de n × (n + 1) — respondendo 35² como 925 em vez de 1225. E nas potências de 2, confundir 2⁸ com a multiplicação 2 × 8 = 16.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "25²",
                    answer = 625,
                    hint = "Multiplique a dezena 2 pelo sucessor 3 (2 × 3 = 6) e anexe 25.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "65²",
                    answer = 4225,
                    hint = "Faça 6 × 7 = 42 e cole 25 no final.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "2⁹",
                    answer = 512,
                    hint = "Parta da âncora 2⁸ = 256 e dobre uma vez (ou pegue metade de 2¹⁰ = 1024).",
                    allowsNegative = false
                )
            )
        ),
        MentalMathLesson(
            id = "pow_neighbor_diff",
            level = DifficultyLevel.LEVEL_5_EXPONENTS,
            operation = OperationType.EXPONENT,
            title = "Quadrados Vizinhos e Diferença de Quadrados",
            tagline = "Use um quadrado redondo conhecido para saltar ao vizinho ou fatorar a² − b²",
            speedGainBadge = "Atalho algébrico",
            whenToUse = "Ao elevar ao quadrado números a 1 unidade de uma dezena cheia (19², 21², 29², 31²) ou calcular a diferença entre dois quadrados (a² − b²).",
            workedProblem = "19²",
            workedAnswer = "361",
            steps = listOf(
                TechniqueStep(
                    title = "Ancore no quadrado redondo vizinho",
                    detail = "Para 19², comece em 20² = 400. A identidade (n − 1)² = n² − 2n + 1 dá o salto exato sem multiplicação longa.",
                    highlightFormula = "19² = (20 − 1)² = 20² − 2 × 20 + 1"
                ),
                TechniqueStep(
                    title = "Subtraia o dobro da base e some +1",
                    detail = "Retire 40 de 400 e adicione +1. Para o vizinho acima, basta somar o dobro da base mais 1 (ex.: 31² = 900 + 60 + 1 = 961).",
                    highlightFormula = "400 − 40 + 1 = 361"
                ),
                TechniqueStep(
                    title = "Fatore diferenças de quadrados",
                    detail = "Diante de a² − b², evite calcular os dois quadrados separadamente: transforme em (soma) × (diferença).",
                    highlightFormula = "a² − b² = (a + b) × (a − b)"
                ),
                TechniqueStep(
                    title = "Resolva a² − b² em um lance",
                    detail = "Em 12² − 10², some as bases (22) e multiplique pela diferença (2). Muito mais leve do que 144 − 100.",
                    highlightFormula = "12² − 10² = (12 + 10) × (12 − 10) = 22 × 2 = 44"
                )
            ),
            commonPitfall = "Esquecer o \"+ 1\" no final de (n − 1)² e responder 360 em vez de 361 — ou subtrair 1 achando que o sinal negativo afeta o último termo. Tanto em (n + 1)² quanto em (n − 1)², o final é sempre +1 porque (−1)² = +1.",
            practiceDrills = listOf(
                InteractiveDrillExample(
                    prompt = "21²",
                    answer = 441,
                    hint = "Parta de 20² = 400: faça 400 + 2 × 20 + 1 = 400 + 40 + 1.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "29²",
                    answer = 841,
                    hint = "Use 30² = 900: faça 900 − 2 × 30 + 1 = 900 − 60 + 1.",
                    allowsNegative = false
                ),
                InteractiveDrillExample(
                    prompt = "15² − 13²",
                    answer = 56,
                    hint = "Fatore como (15 + 13) × (15 − 13) = 28 × 2.",
                    allowsNegative = false
                )
            )
        )
    )
}
