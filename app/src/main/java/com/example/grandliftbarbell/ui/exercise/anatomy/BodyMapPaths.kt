package com.example.grandliftbarbell.ui.exercise.anatomy

import com.example.grandliftbarbell.domain.model.Muscle

// Kas haritasının çizim verisi. Path'ler SVG path sözdizimindedir (sadece M, L, C, Z); bir şekli
// değiştirince sonucu MuscleMap.kt'deki önizlemede görebilirsiniz.
//
// Koordinatlar: her figür 200 genişliğinde bir alanda, orta çizgi x = 100. Sadece SAĞ yarı (x ≥ 100)
// tanımlıdır; sol yarı çizerken aynalanır. Orta çizgiyi geçen parçalar (baş, boyun, sırttaki trapez)
// iki yarının birleştiği yerde dikiş görünmesin diye x = 99'dan başlar.

/**
 * Bir görünümün (ön ya da arka) parçaları.
 *
 * @property body Kas olmayan bölgeler: baş, boyun, eller, dizler, ayaklar.
 * @property other Takip edilmeyen kaslar (tibialis, kalça yanı); her zaman pasif renkte çizilir.
 * @property muscles Bu görünümde görünen kaslar. Bir kas birden çok parçadan oluşabilir.
 */
internal class BodyFigure(
    val body: List<String>,
    val other: List<String>,
    val muscles: Map<Muscle, List<String>>,
)

internal object BodyMapPaths {
    const val WIDTH = 200f

    /** Figürün dikeyde kapladığı aralık; boşluk kalmasın diye çizim buna göre kırpılır. */
    const val TOP = 10f
    const val BOTTOM = 434f

    val front = BodyFigure(
        body = listOf(
            "M99 13 L100 13 C112 13 120 23 120 37 C120 50 113 59 100 60 L99 60 Z",
            "M99 56 L110 56 C110 65 112 72 116 78 L99 82 Z",
            "M164 253 C172 253 179 259 179 269 C179 280 174 288 168 288 C162 286 160 275 162 263 Z",
            "M120 334 C124 330 132 330 136 334 C137 340 134 345 128 346 C122 345 119 340 120 334 Z",
            "M118 416 L128 416 C132 421 136 426 134 431 L115 431 C114 425 115 420 118 416 Z",
        ),
        other = listOf(
            "M121 350 C129 348 135 353 134 366 C132 386 128 402 125 413 L120 413 C120 392 119 370 121 350 Z",
            "M140 214 C146 222 150 234 152 248 C150 252 148 254 145 254 C143 244 139 235 132 229 C135 224 138 219 140 214 Z",
        ),
        muscles = mapOf(
            Muscle.TRAPS to listOf(
                "M110 64 C114 73 126 80 142 85 L128 88 C122 86 116 84 112 80 C111 75 110 70 110 64 Z",
            ),
            Muscle.FRONT_DELTS to listOf(
                "M135 89 C144 86 152 88 157 94 C158 106 157 119 154 130 C151 119 146 105 135 89 Z",
            ),
            Muscle.SIDE_DELTS to listOf(
                "M152 87 C163 88 172 96 174 108 C175 118 172 125 167 131 C165 117 164 104 160 94 C158 91 155 88 152 87 Z",
            ),
            Muscle.CHEST to listOf(
                "M101 93 C110 91 121 90 130 92 C137 97 142 104 145 112 C140 126 130 135 116 137 C108 138 103 134 101 130 Z",
            ),
            Muscle.BICEPS to listOf(
                "M152 134 C159 130 166 134 169 144 C171 156 168 170 162 180 C156 172 152 160 151 146 C151 141 151 137 152 134 Z",
            ),
            Muscle.FOREARMS to listOf(
                "M159 186 C168 185 175 194 177 206 C179 222 177 238 174 250 L166 250 C162 236 158 220 157 204 C157 196 158 190 159 186 Z",
            ),
            Muscle.ABS to listOf(
                "M101 142 L116 140 C118 147 118 154 117 160 L101 161 Z",
                "M101 164 L117 163 C118 170 118 177 117 183 L101 184 Z",
                "M101 187 L117 186 C118 193 118 199 117 205 L101 206 Z",
                "M101 209 L117 208 C117 222 112 233 101 242 Z",
            ),
            Muscle.OBLIQUES to listOf(
                "M121 141 C130 139 137 135 142 129 C144 148 141 170 138 194 C136 208 132 220 126 228 C122 220 121 208 120 194 Z",
            ),
            Muscle.ADDUCTORS to listOf(
                "M103 250 C110 246 116 247 120 252 C119 268 116 284 112 298 C107 288 104 272 103 250 Z",
            ),
            Muscle.QUADRICEPS to listOf(
                "M126 241 C134 237 140 243 141 257 C141 283 138 306 133 326 C128 318 124 300 123 280 C122 264 122 250 126 241 Z",
                "M147 258 C153 265 155 278 154 292 C152 308 147 322 138 333 C142 310 144 286 144 266 C144 262 145 259 147 258 Z",
                "M118 299 C123 306 127 316 129 327 C125 332 118 330 115 322 C114 314 115 305 118 299 Z",
            ),
            Muscle.CALVES to listOf(
                "M115 350 C106 358 103 376 107 393 C110 398 114 396 117 390 C117 376 117 362 117 351 Z",
                "M138 352 C143 362 143 377 139 389 L136 385 C137 374 137 362 136 354 Z",
            ),
        ),
    )

    val back = BodyFigure(
        body = listOf(
            "M99 13 L100 13 C112 13 120 23 120 37 C120 50 113 59 100 60 L99 60 Z",
            "M99 56 L110 56 C110 65 112 72 116 78 L99 82 Z",
            "M164 253 C172 253 179 259 179 269 C179 280 174 288 168 288 C162 286 160 275 162 263 Z",
            "M118 416 L128 416 C130 421 131 426 130 431 L116 431 C115 425 115 420 118 416 Z",
        ),
        other = emptyList(),
        muscles = mapOf(
            Muscle.OBLIQUES to listOf(
                "M140 192 C142 206 143 220 142 234 C136 230 128 228 120 228 C127 219 134 206 140 192 Z",
            ),
            Muscle.TRAPS to listOf(
                "M99 60 L108 61 C113 72 124 79 140 85 C131 90 123 96 118 104 C112 118 106 134 100 150 L99 150 Z",
            ),
            Muscle.REAR_DELTS to listOf(
                "M140 90 C149 87 157 90 161 98 C156 105 150 110 144 113 C142 105 140 97 140 90 Z",
            ),
            Muscle.SIDE_DELTS to listOf(
                "M152 87 C163 88 172 96 174 108 C175 118 172 125 167 131 C166 120 166 110 164 102 C161 96 157 91 152 87 Z",
            ),
            Muscle.UPPER_BACK to listOf(
                "M122 106 C128 99 135 96 141 99 C144 107 144 116 141 123 C132 124 124 123 117 121 Z",
            ),
            Muscle.LATS to listOf(
                "M114 128 C125 130 136 130 143 128 C146 144 143 166 137 186 C131 194 123 201 116 206 C115 184 114 158 114 128 Z",
            ),
            Muscle.LOWER_BACK to listOf(
                "M101 156 L106 154 C108 176 110 198 113 222 C109 226 105 228 101 228 Z",
            ),
            Muscle.TRICEPS to listOf(
                "M151 122 C161 119 170 126 172 139 C174 154 170 168 164 178 C158 172 152 160 150 145 C150 136 150 128 151 122 Z",
            ),
            Muscle.FOREARMS to listOf(
                "M159 186 C168 185 175 194 177 206 C179 222 177 238 174 250 L166 250 C162 236 158 220 157 204 C157 196 158 190 159 186 Z",
            ),
            Muscle.GLUTES to listOf(
                "M101 236 C115 228 135 230 143 244 C147 258 143 272 133 278 C120 282 108 278 101 272 Z",
            ),
            Muscle.HAMSTRINGS to listOf(
                "M124 284 C132 284 141 284 147 281 C151 297 149 318 139 336 L129 336 C127 318 125 300 124 284 Z",
                "M104 284 C110 284 116 284 121 285 C120 302 118 320 116 336 L109 334 C103 318 101 300 104 284 Z",
            ),
            Muscle.CALVES to listOf(
                "M114 342 C107 354 107 372 115 386 C120 378 122 362 121 344 Z",
                "M124 343 C132 346 137 356 135 370 C133 378 129 384 124 387 C123 372 123 358 124 343 Z",
                "M116 390 C120 394 125 394 129 390 C129 400 128 408 127 413 L119 413 C118 405 117 397 116 390 Z",
            ),
        ),
    )
}
