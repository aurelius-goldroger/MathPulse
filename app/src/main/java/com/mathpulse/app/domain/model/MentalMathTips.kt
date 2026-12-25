package com.mathpulse.app.domain.model

/**
 * Curated, actionable mental calculation strategies in Portuguese (PT-BR)
 * for every [DifficultyLevel] (1 through 10).
 *
 * All collections are pre-allocated and immutable for zero-overhead lookup during gameplay.
 */
object MentalMathTips {

    private val tipsByLevel: Map<DifficultyLevel, List<String>> =
        DifficultyLevel.entries.associateWith { level ->
            when (level) {
                DifficultyLevel.LEVEL_1_ADDITION -> listOf(
                    "Some da esquerda para a direita: em 47 + 36, faça 47 + 30 = 77 e depois + 6 = 83.",
                    "Complete a dezena mais próxima: em 68 + 27, passe 2 para o 68 e some 70 + 25 = 95.",
                    "Use dobros como âncora: 18 + 19 é o dobro de 18 (36) mais 1 = 37.",
                    "Agrupe pares que fecham 10 nas unidades (1+9, 2+8, 3+7, 4+6, 5+5) para acelerar o transporte."
                )

                DifficultyLevel.LEVEL_2_SUBTRACTION -> listOf(
                    "Arredonde o subtraendo e compense: em 83 − 29, faça 83 − 30 = 53 e devolva + 1 = 54.",
                    "Conte para frente em saltos limpos: em 72 − 48, vá de 48 até 50 (+2) e até 72 (+22) → 24.",
                    "Quando o resultado for negativo, inverta e coloque o sinal −: 17 − 25 = −(25 − 17) = −8.",
                    "Some o mesmo ajuste aos dois números para zerar as unidades: 64 − 28 = 66 − 30 = 36."
                )

                DifficultyLevel.LEVEL_3_MULTIPLICATION -> listOf(
                    "Use a distributiva: em 7 × 14, separe em 7 × 10 (70) + 7 × 4 (28) = 98.",
                    "Para multiplicar por 5, multiplique por 10 e divida por 2: 24 × 5 = 240 ÷ 2 = 120.",
                    "Para multiplicar por 9, faça × 10 e subtraia o próprio número: 13 × 9 = 130 − 13 = 117.",
                    "Dobre um fator e divida o outro por 2: 16 × 25 = 8 × 50 = 4 × 100 = 400."
                )

                DifficultyLevel.LEVEL_4_DIVISION -> listOf(
                    "Quebre o dividendo em múltiplos fáceis do divisor: 96 ÷ 6 = (60 + 36) ÷ 6 = 10 + 6 = 16.",
                    "Pense na multiplicação inversa: para a ÷ b, pergunte qual número vezes b resulta em a.",
                    "Para dividir por 4, tire a metade duas vezes: 84 ÷ 4 → 42 → 21.",
                    "Para dividir por 5, dobre o número e corte um zero (÷ 10): 135 ÷ 5 = 270 ÷ 10 = 27."
                )

                DifficultyLevel.LEVEL_5_EXPONENTS -> listOf(
                    "Memorize as âncoras de potência de 2: 2³=8, 2⁴=16, 2⁵=32, 2⁶=64, 2⁸=256 e 2¹⁰=1024.",
                    "Quadrados terminados em 5: multiplique a dezena por (dezena + 1) e junte 25 (35² → 3×4=12 → 1225).",
                    "Use o quadrado vizinho com (n ± 1)² = n² ± 2n + 1: 19² = 400 − 40 + 1 = 361.",
                    "Fixe os cubos pequenos de memória: 2³=8, 3³=27, 4³=64, 5³=125 e 6³=216."
                )

                DifficultyLevel.LEVEL_6_SQUARE_ROOTS -> listOf(
                    "Guarde os marcos de quadrados perfeitos: 10²=100, 12²=144, 15²=225, 20²=400 e 25²=625.",
                    "Use o último dígito para filtrar candidatos: fim em 4 indica raiz terminada em 2 ou 8; fim em 9 indica 3 ou 7.",
                    "Cerque a raiz entre marcos conhecidos: √324 está entre 15² (225) e 20² (400) e termina em 4 → 18.",
                    "Fatore produtos de quadrados perfeitos: √144 = √(4 × 36) = 2 × 6 = 12."
                )

                DifficultyLevel.LEVEL_7_COMBINED -> listOf(
                    "Siga a precedência sem hesitar: parênteses → potências e raízes → × e ÷ → + e −.",
                    "Resolva primeiro o interior dos parênteses e substitua mentalmente por um único valor.",
                    "Coloque fatores comuns em evidência: 4 × 13 + 4 × 7 = 4 × (13 + 7) = 4 × 20 = 80.",
                    "Em operações de mesma prioridade, leia estritamente da esquerda para a direita para evitar erros de sinal."
                )

                DifficultyLevel.LEVEL_8_DERIVATIVES -> listOf(
                    "Regra da potência: d/dx(a·xⁿ) = n·a·xⁿ⁻¹. Baixe o expoente multiplicando e subtraia 1 dele.",
                    "Derive termo a termo antes de substituir x: constantes viram 0 e d/dx(k·x) = k.",
                    "Se avaliar em x = 0, todos os termos com x somem — sobra apenas o coeficiente linear da derivada.",
                    "Se avaliar em x = 1, basta somar os coeficientes após derivar: d/dx(3x² + 5x) → 6 + 5 = 11."
                )

                DifficultyLevel.LEVEL_9_INTEGRALS -> listOf(
                    "Atalho do Teorema Fundamental do Cálculo: ∫ₐᵇ f(x) dx = [F(b) − F(a)].",
                    "Antiderivada de potência: ∫ a·xⁿ dx = (a / (n + 1))·xⁿ⁺¹. Some 1 ao expoente e divida por ele.",
                    "Em polinômios com limite inferior a = 0, F(0) = 0; basta calcular F(b) diretamente.",
                    "Para constante c, visualize um retângulo: ∫ₐᵇ c dx = c·(b − a). Ex.: ∫₂⁶ 5 dx = 5 × 4 = 20."
                )

                DifficultyLevel.LEVEL_10_MASTER -> listOf(
                    "Classifique o padrão em menos de meio segundo (aritmética, potência, derivada ou integral) antes de calcular.",
                    "Decomponha expressões longas em blocos ancorados e descarte números intermediários já usados.",
                    "Valide rapidamente o sinal e o último dígito antes de concluir o cálculo mental.",
                    "Mantenha ritmo constante: regularidade protege o combo e vale mais pontos que chutes apressados."
                )
            }
        }

    /**
     * Returns all mental math tips curated for the given [level].
     */
    fun tipsFor(level: DifficultyLevel): List<String> =
        tipsByLevel[level].orEmpty()

    /**
     * Deterministically selects a tip for the given [level] using [seed].
     * Safely handles negative seeds including [Int.MIN_VALUE].
     */
    fun randomTip(level: DifficultyLevel, seed: Int = 0): String {
        val tips = tipsFor(level)
        if (tips.isEmpty()) return ""
        return tips[seed.mod(tips.size)]
    }
}
