package app.lunarium.domain.astronomy

enum class StarSpectralTint { WARM, WHITE, COOL }

data class SkyStarDef(
    val id: String,
    val nameEn: String,
    val nameRu: String,
    val raHours: Double,
    val decDeg: Double,
    val mag: Double,
    val constellationId: String? = null,
    val tint: StarSpectralTint = StarSpectralTint.WHITE,
    val isHero: Boolean = false,
)

data class SkyConstellationDef(
    val id: String,
    val nameEn: String,
    val nameRu: String,
    val segments: List<Pair<String, String>>,
)

data class GalacticPlanePoint(
    val galLonDeg: Double,
    val raHours: Double,
    val decDeg: Double,
    val brightness: Float,
)

/**
 * Curated J2000 catalog of 106 real bright stars, 14 iconic constellations, and the Milky Way plane (b = 0°).
 */
object StarAtlasCatalog {
    val STARS: List<SkyStarDef> = listOf(
        // Ursa Major (Большая Медведица)
        SkyStarDef("uma_dubhe", "Dubhe", "Дубхе", 11.0621, 61.751, 1.79, "uma", StarSpectralTint.WARM),
        SkyStarDef("uma_merak", "Merak", "Мерак", 11.0307, 56.382, 2.37, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_phecda", "Phecda", "Фекда", 11.8972, 53.695, 2.44, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_megrez", "Megrez", "Мегрец", 12.2571, 57.033, 3.31, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_alioth", "Alioth", "Алиот", 12.9005, 55.960, 1.77, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_mizar", "Mizar", "Мицар", 13.3987, 54.925, 2.23, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_alkaid", "Alkaid", "Алькаид", 13.7923, 49.313, 1.86, "uma", StarSpectralTint.COOL),
        SkyStarDef("uma_muscida", "Muscida", "Мусцида", 8.5038, 60.718, 3.36, "uma", StarSpectralTint.WARM),
        // Ursa Minor (Малая Медведица)
        SkyStarDef("umi_polaris", "Polaris", "Полярная", 2.5303, 89.264, 1.98, "umi", StarSpectralTint.WARM, true),
        SkyStarDef("umi_yildun", "Yildun", "Йильдун", 17.5369, 86.586, 4.36, "umi", StarSpectralTint.WHITE),
        SkyStarDef("umi_eps", "Eps UMi", "ε М.Медв.", 16.7662, 82.037, 4.23, "umi", StarSpectralTint.WARM),
        SkyStarDef("umi_zeta", "Zeta UMi", "ζ М.Медв.", 15.7343, 77.794, 4.32, "umi", StarSpectralTint.WHITE),
        SkyStarDef("umi_eta", "Eta UMi", "η М.Медв.", 16.2918, 75.755, 4.95, "umi", StarSpectralTint.WHITE),
        SkyStarDef("umi_pherkad", "Pherkad", "Феркад", 15.3455, 71.834, 3.05, "umi", StarSpectralTint.WHITE),
        SkyStarDef("umi_kochab", "Kochab", "Кохаб", 14.8451, 74.156, 2.08, "umi", StarSpectralTint.WARM),
        // Cassiopeia (Кассиопея)
        SkyStarDef("cas_caph", "Caph", "Каф", 0.1529, 59.150, 2.27, "cas", StarSpectralTint.WHITE),
        SkyStarDef("cas_schedar", "Schedar", "Шедар", 0.6751, 56.537, 2.23, "cas", StarSpectralTint.WARM),
        SkyStarDef("cas_gamma", "Gamma Cas", "γ Касс.", 0.9451, 60.717, 2.47, "cas", StarSpectralTint.COOL),
        SkyStarDef("cas_ruchbah", "Ruchbah", "Рукба", 1.4303, 60.235, 2.68, "cas", StarSpectralTint.WHITE),
        SkyStarDef("cas_segin", "Segin", "Сегин", 1.9066, 63.670, 3.37, "cas", StarSpectralTint.COOL),
        // Orion (Орион)
        SkyStarDef("ori_betelgeuse", "Betelgeuse", "Бетельгейзе", 5.9195, 7.407, 0.42, "ori", StarSpectralTint.WARM, true),
        SkyStarDef("ori_bellatrix", "Bellatrix", "Беллатрикс", 5.4189, 6.350, 1.64, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_mintaka", "Mintaka", "Минтака", 5.5334, -0.299, 2.23, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_alnilam", "Alnilam", "Альнилам", 5.6036, -1.202, 1.70, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_alnitak", "Alnitak", "Альнитак", 5.6793, -1.943, 1.77, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_saiph", "Saiph", "Саиф", 5.7959, -9.670, 2.09, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_rigel", "Rigel", "Ригель", 5.2423, -8.202, 0.13, "ori", StarSpectralTint.COOL, true),
        SkyStarDef("ori_meissa", "Meissa", "Меисса", 5.5856, 9.934, 3.39, "ori", StarSpectralTint.COOL),
        // Cygnus (Лебедь)
        SkyStarDef("cyg_deneb", "Deneb", "Денеб", 20.6905, 45.280, 1.25, "cyg", StarSpectralTint.WHITE, true),
        SkyStarDef("cyg_sadr", "Sadr", "Садр", 20.3705, 40.257, 2.20, "cyg", StarSpectralTint.WARM),
        SkyStarDef("cyg_albireo", "Albireo", "Альбирео", 19.5124, 27.960, 3.08, "cyg", StarSpectralTint.WARM),
        SkyStarDef("cyg_gienah", "Gienah", "Гиенах", 20.7702, 33.970, 2.46, "cyg", StarSpectralTint.WARM),
        SkyStarDef("cyg_fawaris", "Fawaris", "δ Лебедя", 19.7496, 45.131, 2.87, "cyg", StarSpectralTint.WHITE),
        // Lyra (Лира)
        SkyStarDef("lyr_vega", "Vega", "Вега", 18.6156, 38.784, 0.03, "lyr", StarSpectralTint.COOL, true),
        SkyStarDef("lyr_eps", "Eps Lyr", "ε Лиры", 18.7392, 39.670, 3.89, "lyr", StarSpectralTint.WHITE),
        SkyStarDef("lyr_zeta", "Zeta Lyr", "ζ Лиры", 18.7460, 37.605, 4.36, "lyr", StarSpectralTint.WHITE),
        SkyStarDef("lyr_sheliak", "Sheliak", "Шелиак", 18.8347, 33.363, 3.52, "lyr", StarSpectralTint.WHITE),
        SkyStarDef("lyr_sulafat", "Sulafat", "Сулафат", 18.9824, 32.690, 3.24, "lyr", StarSpectralTint.COOL),
        // Aquila (Орёл)
        SkyStarDef("aql_altair", "Altair", "Альтаир", 19.8464, 8.868, 0.77, "aql", StarSpectralTint.WHITE, true),
        SkyStarDef("aql_tarazed", "Tarazed", "Таразед", 19.7710, 10.613, 2.72, "aql", StarSpectralTint.WARM),
        SkyStarDef("aql_alshain", "Alshain", "Альшаин", 19.9219, 6.407, 3.71, "aql", StarSpectralTint.WARM),
        SkyStarDef("aql_okab", "Okab", "Окаб", 19.0902, 13.863, 2.99, "aql", StarSpectralTint.WHITE),
        SkyStarDef("aql_theta", "Theta Aql", "θ Орла", 20.1883, -0.821, 3.23, "aql", StarSpectralTint.COOL),
        // Taurus (Телец)
        SkyStarDef("tau_aldebaran", "Aldebaran", "Альдебаран", 4.5987, 16.509, 0.85, "tau", StarSpectralTint.WARM, true),
        SkyStarDef("tau_elnath", "Elnath", "Эльнат", 5.4382, 28.607, 1.65, "tau", StarSpectralTint.COOL),
        SkyStarDef("tau_zeta", "Zeta Tau", "ζ Тельца", 5.6274, 21.143, 3.00, "tau", StarSpectralTint.COOL),
        SkyStarDef("tau_ain", "Ain", "Аин", 4.4769, 19.180, 3.53, "tau", StarSpectralTint.WARM),
        SkyStarDef("tau_hyadum1", "Hyadum I", "γ Тельца", 4.3299, 15.628, 3.65, "tau", StarSpectralTint.WARM),
        SkyStarDef("tau_hyadum2", "Hyadum II", "δ Тельца", 4.3822, 17.543, 3.77, "tau", StarSpectralTint.WARM),
        SkyStarDef("tau_alcyone", "Alcyone", "Альциона", 3.7914, 24.105, 2.87, "tau", StarSpectralTint.COOL),
        // Gemini (Близнецы)
        SkyStarDef("gem_castor", "Castor", "Кастор", 7.5767, 31.888, 1.58, "gem", StarSpectralTint.WHITE),
        SkyStarDef("gem_pollux", "Pollux", "Поллукс", 7.7553, 28.026, 1.14, "gem", StarSpectralTint.WARM, true),
        SkyStarDef("gem_alhena", "Alhena", "Альхена", 6.6285, 16.399, 1.93, "gem", StarSpectralTint.WHITE),
        SkyStarDef("gem_wasat", "Wasat", "Васат", 7.3353, 21.982, 3.53, "gem", StarSpectralTint.WHITE),
        SkyStarDef("gem_mebsuta", "Mebsuta", "Мебсута", 6.7322, 25.131, 3.06, "gem", StarSpectralTint.WARM),
        SkyStarDef("gem_tejat", "Tejat", "Тежат", 6.3827, 22.514, 2.88, "gem", StarSpectralTint.WARM),
        SkyStarDef("gem_mekbuda", "Mekbuda", "Мекбуда", 7.0685, 20.570, 3.98, "gem", StarSpectralTint.WARM),
        SkyStarDef("gem_propus", "Propus", "Пропус", 6.2476, 22.507, 3.31, "gem", StarSpectralTint.WARM),
        // Leo (Лев)
        SkyStarDef("leo_regulus", "Regulus", "Регул", 10.1395, 11.967, 1.35, "leo", StarSpectralTint.COOL, true),
        SkyStarDef("leo_denebola", "Denebola", "Денебола", 11.8177, 14.572, 2.14, "leo", StarSpectralTint.WHITE),
        SkyStarDef("leo_algieba", "Algieba", "Альгиеба", 10.3329, 19.841, 2.08, "leo", StarSpectralTint.WARM),
        SkyStarDef("leo_zosma", "Zosma", "Зосма", 11.2351, 20.524, 2.56, "leo", StarSpectralTint.WHITE),
        SkyStarDef("leo_chertan", "Chertan", "Чертан", 11.2373, 15.430, 3.33, "leo", StarSpectralTint.WHITE),
        SkyStarDef("leo_adhafera", "Adhafera", "Адхафера", 10.2782, 23.417, 3.44, "leo", StarSpectralTint.WHITE),
        SkyStarDef("leo_rasalas", "Rasalas", "Расалас", 9.8794, 26.007, 3.88, "leo", StarSpectralTint.WARM),
        SkyStarDef("leo_algenubi", "Algenubi", "Альгенуби", 9.7642, 23.774, 2.98, "leo", StarSpectralTint.WARM),
        // Auriga (Возничий)
        SkyStarDef("aur_capella", "Capella", "Капелла", 5.2782, 45.998, 0.08, "aur", StarSpectralTint.WARM, true),
        SkyStarDef("aur_menkalinan", "Menkalinan", "Менкалинан", 5.9921, 44.947, 1.90, "aur", StarSpectralTint.WHITE),
        SkyStarDef("aur_mahasim", "Mahasim", "Махасим", 5.9951, 37.213, 2.62, "aur", StarSpectralTint.WHITE),
        SkyStarDef("aur_hassaleh", "Hassaleh", "Хассалех", 4.9499, 33.166, 2.69, "aur", StarSpectralTint.WARM),
        SkyStarDef("aur_almaaz", "Almaaz", "Альмааз", 5.0325, 43.823, 2.99, "aur", StarSpectralTint.WARM),
        SkyStarDef("aur_haedus", "Haedus", "η Возн.", 5.1086, 41.234, 3.17, "aur", StarSpectralTint.COOL),
        // Pegasus (Пегас)
        SkyStarDef("peg_markab", "Markab", "Маркаб", 23.0793, 15.205, 2.49, "peg", StarSpectralTint.COOL),
        SkyStarDef("peg_scheat", "Scheat", "Шеат", 23.0629, 28.083, 2.42, "peg", StarSpectralTint.WARM),
        SkyStarDef("peg_algenib", "Algenib", "Альгениб", 0.2206, 15.184, 2.83, "peg", StarSpectralTint.COOL),
        SkyStarDef("peg_enif", "Enif", "Эниф", 21.7364, 9.875, 2.38, "peg", StarSpectralTint.WARM),
        SkyStarDef("peg_homam", "Homam", "Хомам", 22.6912, 10.831, 3.41, "peg", StarSpectralTint.COOL),
        SkyStarDef("peg_matar", "Matar", "Матар", 22.7167, 30.221, 2.94, "peg", StarSpectralTint.WARM),
        SkyStarDef("peg_biham", "Biham", "Бихам", 22.1700, 6.198, 3.53, "peg", StarSpectralTint.WHITE),
        // Perseus (Персей)
        SkyStarDef("per_mirfak", "Mirfak", "Мирфак", 3.4054, 49.861, 1.79, "per", StarSpectralTint.WHITE),
        SkyStarDef("per_algol", "Algol", "Алголь", 3.1361, 40.956, 2.12, "per", StarSpectralTint.COOL),
        SkyStarDef("per_atik", "Atik", "Атик", 3.9019, 31.884, 2.85, "per", StarSpectralTint.COOL),
        SkyStarDef("per_eps", "Eps Per", "ε Персея", 3.9641, 40.010, 2.89, "per", StarSpectralTint.COOL),
        SkyStarDef("per_delta", "Delta Per", "δ Персея", 3.7155, 47.788, 3.01, "per", StarSpectralTint.COOL),
        SkyStarDef("per_gamma", "Gamma Per", "γ Персея", 3.0799, 53.506, 2.93, "per", StarSpectralTint.WARM),
        SkyStarDef("per_eta", "Eta Per", "Мирам", 2.8447, 55.895, 3.76, "per", StarSpectralTint.WARM),
        SkyStarDef("per_rho", "Rho Per", "ρ Персея", 3.0862, 38.840, 3.39, "per", StarSpectralTint.WARM),
        // Scorpius (Скорпион)
        SkyStarDef("sco_antares", "Antares", "Антарес", 16.4901, -26.432, 0.96, "sco", StarSpectralTint.WARM, true),
        SkyStarDef("sco_shaula", "Shaula", "Шаула", 17.5601, -37.104, 1.63, "sco", StarSpectralTint.COOL),
        SkyStarDef("sco_sargas", "Sargas", "Саргас", 17.6220, -42.998, 1.87, "sco", StarSpectralTint.WHITE),
        SkyStarDef("sco_dschubba", "Dschubba", "Джубба", 16.0056, -22.622, 2.32, "sco", StarSpectralTint.COOL),
        SkyStarDef("sco_graffias", "Graffias", "Граффиас", 16.0906, -19.805, 2.62, "sco", StarSpectralTint.COOL),
        SkyStarDef("sco_larawag", "Larawag", "Лараваг", 16.8361, -34.293, 2.29, "sco", StarSpectralTint.WARM),
        SkyStarDef("sco_girtab", "Girtab", "Гиртаб", 17.7082, -39.030, 2.41, "sco", StarSpectralTint.COOL),
        SkyStarDef("sco_wei", "Wei", "μ Скорп.", 16.8648, -38.047, 3.00, "sco", StarSpectralTint.COOL),
        SkyStarDef("sco_zeta", "Zeta Sco", "ζ Скорп.", 16.9098, -42.361, 3.62, "sco", StarSpectralTint.WARM),
        SkyStarDef("sco_tau", "Tau Sco", "τ Скорп.", 16.5981, -28.216, 2.82, "sco", StarSpectralTint.COOL),
        // Bright landmarks & connectors
        SkyStarDef("sirius", "Sirius", "Сириус", 6.7525, -16.716, -1.46, null, StarSpectralTint.COOL, true),
        SkyStarDef("procyon", "Procyon", "Процион", 7.6550, 5.225, 0.34, null, StarSpectralTint.WHITE, true),
        SkyStarDef("arcturus", "Arcturus", "Арктур", 14.2610, 19.182, -0.05, null, StarSpectralTint.WARM, true),
        SkyStarDef("spica", "Spica", "Спика", 13.4199, -11.161, 0.97, null, StarSpectralTint.COOL, true),
        SkyStarDef("fomalhaut", "Fomalhaut", "Фомальгаут", 22.9608, -29.622, 1.16, null, StarSpectralTint.WHITE, true),
        SkyStarDef("canopus", "Canopus", "Канопус", 6.3992, -52.696, -0.74, null, StarSpectralTint.WHITE, true),
        SkyStarDef("and_alpheratz", "Alpheratz", "Альферац", 0.1398, 29.091, 2.06, null, StarSpectralTint.COOL),
        SkyStarDef("rigil_kent", "Alpha Cen", "α Центавра", 14.6601, -60.834, -0.01, null, StarSpectralTint.WARM),
        SkyStarDef("achernar", "Achernar", "Ахернар", 1.6286, -57.237, 0.46, null, StarSpectralTint.COOL),
    )

    val CONSTELLATIONS: List<SkyConstellationDef> = listOf(
        SkyConstellationDef("uma", "Ursa Major", "Большая Медведица", listOf(
            "uma_dubhe" to "uma_merak", "uma_merak" to "uma_phecda", "uma_phecda" to "uma_megrez",
            "uma_megrez" to "uma_dubhe", "uma_megrez" to "uma_alioth", "uma_alioth" to "uma_mizar",
            "uma_mizar" to "uma_alkaid", "uma_dubhe" to "uma_muscida",
        )),
        SkyConstellationDef("umi", "Ursa Minor", "Малая Медведица", listOf(
            "umi_polaris" to "umi_yildun", "umi_yildun" to "umi_eps", "umi_eps" to "umi_zeta",
            "umi_zeta" to "umi_kochab", "umi_kochab" to "umi_pherkad", "umi_pherkad" to "umi_eta", "umi_eta" to "umi_zeta",
        )),
        SkyConstellationDef("cas", "Cassiopeia", "Кассиопея", listOf(
            "cas_caph" to "cas_schedar", "cas_schedar" to "cas_gamma", "cas_gamma" to "cas_ruchbah", "cas_ruchbah" to "cas_segin",
        )),
        SkyConstellationDef("ori", "Orion", "Орион", listOf(
            "ori_meissa" to "ori_betelgeuse", "ori_meissa" to "ori_bellatrix",
            "ori_betelgeuse" to "ori_bellatrix", "ori_bellatrix" to "ori_mintaka", "ori_mintaka" to "ori_alnilam",
            "ori_alnilam" to "ori_alnitak", "ori_alnitak" to "ori_betelgeuse", "ori_mintaka" to "ori_rigel",
            "ori_rigel" to "ori_saiph", "ori_saiph" to "ori_alnitak",
        )),
        SkyConstellationDef("cyg", "Cygnus", "Лебедь", listOf(
            "cyg_deneb" to "cyg_sadr", "cyg_sadr" to "cyg_albireo", "cyg_fawaris" to "cyg_sadr", "cyg_sadr" to "cyg_gienah",
        )),
        SkyConstellationDef("lyr", "Lyra", "Лира", listOf(
            "lyr_vega" to "lyr_eps", "lyr_vega" to "lyr_zeta", "lyr_eps" to "lyr_zeta",
            "lyr_zeta" to "lyr_sheliak", "lyr_sheliak" to "lyr_sulafat", "lyr_sulafat" to "lyr_zeta",
        )),
        SkyConstellationDef("aql", "Aquila", "Орёл", listOf(
            "aql_tarazed" to "aql_altair", "aql_altair" to "aql_alshain", "aql_tarazed" to "aql_okab", "aql_alshain" to "aql_theta",
        )),
        SkyConstellationDef("tau", "Taurus", "Телец", listOf(
            "tau_elnath" to "tau_ain", "tau_ain" to "tau_hyadum2", "tau_hyadum2" to "tau_hyadum1",
            "tau_hyadum1" to "tau_aldebaran", "tau_aldebaran" to "tau_zeta", "tau_ain" to "tau_alcyone",
        )),
        SkyConstellationDef("gem", "Gemini", "Близнецы", listOf(
            "gem_castor" to "gem_pollux", "gem_castor" to "gem_mebsuta", "gem_mebsuta" to "gem_tejat",
            "gem_tejat" to "gem_propus", "gem_pollux" to "gem_wasat", "gem_wasat" to "gem_mekbuda", "gem_mekbuda" to "gem_alhena",
        )),
        SkyConstellationDef("leo", "Leo", "Лев", listOf(
            "leo_regulus" to "leo_algieba", "leo_algieba" to "leo_adhafera", "leo_adhafera" to "leo_rasalas",
            "leo_rasalas" to "leo_algenubi", "leo_algieba" to "leo_zosma", "leo_zosma" to "leo_denebola",
            "leo_denebola" to "leo_chertan", "leo_chertan" to "leo_regulus", "leo_zosma" to "leo_chertan",
        )),
        SkyConstellationDef("aur", "Auriga", "Возничий", listOf(
            "aur_capella" to "aur_menkalinan", "aur_menkalinan" to "aur_mahasim", "aur_mahasim" to "tau_elnath",
            "tau_elnath" to "aur_hassaleh", "aur_hassaleh" to "aur_haedus", "aur_haedus" to "aur_almaaz", "aur_almaaz" to "aur_capella",
        )),
        SkyConstellationDef("peg", "Pegasus", "Пегас", listOf(
            "peg_markab" to "peg_scheat", "peg_scheat" to "and_alpheratz", "and_alpheratz" to "peg_algenib",
            "peg_algenib" to "peg_markab", "peg_scheat" to "peg_matar", "peg_markab" to "peg_homam", "peg_homam" to "peg_biham", "peg_biham" to "peg_enif",
        )),
        SkyConstellationDef("per", "Perseus", "Персей", listOf(
            "per_eta" to "per_gamma", "per_gamma" to "per_mirfak", "per_mirfak" to "per_delta",
            "per_delta" to "per_eps", "per_eps" to "per_atik", "per_mirfak" to "per_algol", "per_algol" to "per_rho",
        )),
        SkyConstellationDef("sco", "Scorpius", "Скорпион", listOf(
            "sco_graffias" to "sco_dschubba", "sco_dschubba" to "sco_antares", "sco_antares" to "sco_tau",
            "sco_tau" to "sco_larawag", "sco_larawag" to "sco_wei", "sco_wei" to "sco_zeta",
            "sco_zeta" to "sco_sargas", "sco_sargas" to "sco_girtab", "sco_girtab" to "sco_shaula",
        )),
    )

    val MILKY_WAY_GALACTIC_PLANE: List<GalacticPlanePoint> = listOf(
        GalacticPlanePoint(0.0, 17.7603, -28.936, 1.00f),
        GalacticPlanePoint(15.0, 18.2977, -15.903, 0.90f),
        GalacticPlanePoint(30.0, 18.7681, -2.609, 0.78f),
        GalacticPlanePoint(45.0, 19.2285, 10.724, 0.72f),
        GalacticPlanePoint(60.0, 19.7318, 23.890, 0.76f),
        GalacticPlanePoint(75.0, 20.3486, 36.606, 0.86f),
        GalacticPlanePoint(90.0, 21.2003, 48.330, 0.74f),
        GalacticPlanePoint(105.0, 22.4998, 57.860, 0.68f),
        GalacticPlanePoint(120.0, 0.4301, 62.726, 0.66f),
        GalacticPlanePoint(135.0, 2.5320, 60.496, 0.58f),
        GalacticPlanePoint(150.0, 4.0745, 52.420, 0.50f),
        GalacticPlanePoint(165.0, 5.0704, 41.352, 0.44f),
        GalacticPlanePoint(180.0, 5.7603, 28.936, 0.42f),
        GalacticPlanePoint(195.0, 6.2977, 15.903, 0.46f),
        GalacticPlanePoint(210.0, 6.7681, 2.609, 0.50f),
        GalacticPlanePoint(225.0, 7.2285, -10.724, 0.54f),
        GalacticPlanePoint(240.0, 7.7318, -23.890, 0.62f),
        GalacticPlanePoint(255.0, 8.3486, -36.606, 0.70f),
        GalacticPlanePoint(270.0, 9.2003, -48.330, 0.78f),
        GalacticPlanePoint(285.0, 10.4998, -57.860, 0.82f),
        GalacticPlanePoint(300.0, 12.4301, -62.726, 0.80f),
        GalacticPlanePoint(315.0, 14.5320, -60.496, 0.82f),
        GalacticPlanePoint(330.0, 16.0745, -52.420, 0.88f),
        GalacticPlanePoint(345.0, 17.0704, -41.352, 0.95f),
    )
}
