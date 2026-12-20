package app.lunarium.domain.astronomy

/**
 * Extended J2000 stars and classic IAU / Stellarium / Sky & Telescope contours for all 14 constellations.
 */
internal object StarAtlasConstellations {
    val EXTRA_STARS: List<SkyStarDef> = listOf(
        // Ursa Major — head, neck, torso, front & hind legs
        SkyStarDef("uma_23", "23 UMa", "23 Б.Медв.", 9.5255, 63.062, 3.65, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_upsilon", "Upsilon UMa", "υ Б.Медв.", 9.8498, 59.039, 3.79, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_phi", "Phi UMa", "φ Б.Медв.", 9.8684, 54.064, 4.60, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_theta", "Theta UMa", "θ Б.Медв.", 9.5476, 51.677, 3.17, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_iota", "Talitha", "Талита", 8.9868, 48.042, 3.14, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_kappa", "Alkaphrah", "Алькафра", 9.0604, 47.156, 3.60, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_chi", "Chi UMa", "χ Б.Медв.", 11.7675, 47.779, 3.72, "uma", StarSpectralTint.WARM),
        SkyStarDef("uma_psi", "Psi UMa", "ψ Б.Медв.", 11.1611, 44.499, 3.01, "uma", StarSpectralTint.WARM),
        SkyStarDef("uma_lambda", "Tania Borealis", "Тания Сев.", 10.2849, 42.914, 3.45, "uma", StarSpectralTint.WHITE),
        SkyStarDef("uma_mu", "Tania Australis", "Тания Юж.", 10.3721, 41.499, 3.06, "uma", StarSpectralTint.WARM),
        SkyStarDef("uma_nu", "Alula Borealis", "Алула Сев.", 11.3080, 33.094, 3.49, "uma", StarSpectralTint.WARM),
        SkyStarDef("uma_xi", "Alula Australis", "Алула Юж.", 11.3030, 31.529, 4.26, "uma", StarSpectralTint.WARM),
        // Orion — western bow/shield, raised arm/club, Orion's sword
        SkyStarDef("ori_pi1", "Pi1 Ori", "π1 Ориона", 4.9149, 10.151, 4.74, "ori", StarSpectralTint.WHITE),
        SkyStarDef("ori_pi2", "Pi2 Ori", "π2 Ориона", 4.8435, 8.900, 4.35, "ori", StarSpectralTint.WHITE),
        SkyStarDef("ori_pi3", "Tabit", "Табит", 4.8307, 6.961, 3.16, "ori", StarSpectralTint.WHITE),
        SkyStarDef("ori_pi4", "Pi4 Ori", "π4 Ориона", 4.8534, 5.605, 3.69, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_pi5", "Pi5 Ori", "π5 Ориона", 4.9042, 2.441, 3.71, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_pi6", "Pi6 Ori", "π6 Ориона", 4.9758, 1.714, 4.47, "ori", StarSpectralTint.WARM),
        SkyStarDef("ori_mu", "Mu Ori", "μ Ориона", 6.0397, 9.647, 4.13, "ori", StarSpectralTint.WHITE),
        SkyStarDef("ori_xi", "Xi Ori", "ξ Ориона", 6.1990, 14.209, 4.47, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_nu", "Nu Ori", "ν Ориона", 6.1262, 14.769, 4.42, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_chi1", "Chi1 Ori", "χ1 Ориона", 5.9061, 20.276, 4.41, "ori", StarSpectralTint.WARM),
        SkyStarDef("ori_theta", "Theta1 Ori", "θ1 Ориона", 5.5879, -5.390, 5.13, "ori", StarSpectralTint.COOL),
        SkyStarDef("ori_iota", "Hatysa", "Хатиса", 5.5906, -5.910, 2.77, "ori", StarSpectralTint.COOL),
        // Perseus — head helmet & shoulder arc
        SkyStarDef("per_tau", "Tau Per", "τ Персея", 2.7543, 52.763, 3.95, "per", StarSpectralTint.WARM),
        SkyStarDef("per_theta", "Theta Per", "θ Персея", 2.7367, 49.228, 4.11, "per", StarSpectralTint.WHITE),
        SkyStarDef("per_iota", "Iota Per", "ι Персея", 3.1511, 49.613, 4.06, "per", StarSpectralTint.WARM),
        SkyStarDef("per_kappa", "Misam", "Мисам", 3.1583, 44.858, 3.80, "per", StarSpectralTint.WARM),
        SkyStarDef("per_xi", "Menkib", "Менкиб", 3.9828, 35.791, 4.04, "per", StarSpectralTint.COOL),
        // Cygnus — outer wings
        SkyStarDef("cyg_iota", "Iota Cyg", "ι Лебедя", 19.4951, 51.730, 3.76, "cyg", StarSpectralTint.WHITE),
        SkyStarDef("cyg_kappa", "Kappa Cyg", "κ Лебедя", 19.2851, 53.368, 3.81, "cyg", StarSpectralTint.WARM),
        SkyStarDef("cyg_zeta", "Zeta Cyg", "ζ Лебедя", 21.2156, 30.227, 3.26, "cyg", StarSpectralTint.WARM),
        // Lyra — parallelogram corner
        SkyStarDef("lyr_delta2", "Delta2 Lyr", "δ2 Лиры", 18.9084, 36.899, 4.22, "lyr", StarSpectralTint.WARM),
        // Aquila — spine, tail & outer wing
        SkyStarDef("aql_delta", "Delta Aql", "δ Орла", 19.4250, 3.115, 3.37, "aql", StarSpectralTint.WHITE),
        SkyStarDef("aql_lambda", "Lambda Aql", "λ Орла", 19.1041, -4.883, 3.43, "aql", StarSpectralTint.COOL),
        SkyStarDef("aql_epsilon", "Eps Aql", "ε Орла", 18.9937, 15.068, 4.02, "aql", StarSpectralTint.WARM),
        // Taurus — Hyades V vertex star
        SkyStarDef("tau_theta", "Chamukuy", "θ2 Тельца", 4.4777, 15.871, 3.40, "tau", StarSpectralTint.WHITE),
        // Leo — Sickle bend star
        SkyStarDef("leo_eta", "Eta Leo", "η Льва", 10.1222, 16.763, 3.49, "leo", StarSpectralTint.WHITE),
        // Auriga — Kids triangle corner
        SkyStarDef("aur_zeta", "Saclateni", "ζ Возн.", 5.0413, 41.076, 3.75, "aur", StarSpectralTint.WARM),
        // Scorpius — lower claw
        SkyStarDef("sco_pi", "Fang", "π Скорп.", 15.9809, -26.114, 2.89, "sco", StarSpectralTint.COOL),
    )

    val CONSTELLATIONS: List<SkyConstellationDef> = listOf(
        SkyConstellationDef("uma", "Ursa Major", "Большая Медведица", listOf(
            "uma_dubhe" to "uma_merak", "uma_merak" to "uma_phecda", "uma_phecda" to "uma_megrez",
            "uma_megrez" to "uma_dubhe", "uma_megrez" to "uma_alioth", "uma_alioth" to "uma_mizar",
            "uma_mizar" to "uma_alkaid",
            "uma_dubhe" to "uma_23", "uma_23" to "uma_muscida", "uma_muscida" to "uma_upsilon",
            "uma_upsilon" to "uma_23", "uma_upsilon" to "uma_merak",
            "uma_upsilon" to "uma_phi", "uma_phi" to "uma_theta", "uma_theta" to "uma_iota", "uma_iota" to "uma_kappa",
            "uma_phecda" to "uma_chi", "uma_chi" to "uma_psi", "uma_psi" to "uma_mu", "uma_mu" to "uma_lambda",
            "uma_chi" to "uma_nu", "uma_nu" to "uma_xi",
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
            "ori_bellatrix" to "ori_pi3", "ori_pi1" to "ori_pi2", "ori_pi2" to "ori_pi3",
            "ori_pi3" to "ori_pi4", "ori_pi4" to "ori_pi5", "ori_pi5" to "ori_pi6",
            "ori_betelgeuse" to "ori_mu", "ori_mu" to "ori_xi", "ori_xi" to "ori_nu", "ori_nu" to "ori_chi1",
            "ori_alnilam" to "ori_theta", "ori_theta" to "ori_iota",
        )),
        SkyConstellationDef("cyg", "Cygnus", "Лебедь", listOf(
            "cyg_deneb" to "cyg_sadr", "cyg_sadr" to "cyg_albireo",
            "cyg_sadr" to "cyg_fawaris", "cyg_fawaris" to "cyg_iota", "cyg_iota" to "cyg_kappa",
            "cyg_sadr" to "cyg_gienah", "cyg_gienah" to "cyg_zeta",
        )),
        SkyConstellationDef("lyr", "Lyra", "Лира", listOf(
            "lyr_vega" to "lyr_eps", "lyr_vega" to "lyr_zeta", "lyr_eps" to "lyr_zeta",
            "lyr_zeta" to "lyr_sheliak", "lyr_sheliak" to "lyr_sulafat",
            "lyr_sulafat" to "lyr_delta2", "lyr_delta2" to "lyr_zeta",
        )),
        SkyConstellationDef("aql", "Aquila", "Орёл", listOf(
            "aql_tarazed" to "aql_altair", "aql_altair" to "aql_alshain",
            "aql_tarazed" to "aql_okab", "aql_okab" to "aql_epsilon", "aql_okab" to "aql_delta",
            "aql_altair" to "aql_delta", "aql_alshain" to "aql_theta", "aql_theta" to "aql_delta",
            "aql_delta" to "aql_lambda",
        )),
        SkyConstellationDef("tau", "Taurus", "Телец", listOf(
            "tau_aldebaran" to "tau_theta", "tau_theta" to "tau_hyadum1", "tau_hyadum1" to "tau_hyadum2",
            "tau_hyadum2" to "tau_ain", "tau_ain" to "tau_elnath", "tau_aldebaran" to "tau_zeta",
        )),
        SkyConstellationDef("gem", "Gemini", "Близнецы", listOf(
            "gem_castor" to "gem_pollux", "gem_castor" to "gem_mebsuta", "gem_mebsuta" to "gem_tejat",
            "gem_tejat" to "gem_propus", "gem_pollux" to "gem_wasat", "gem_wasat" to "gem_mekbuda", "gem_mekbuda" to "gem_alhena",
        )),
        SkyConstellationDef("leo", "Leo", "Лев", listOf(
            "leo_regulus" to "leo_eta", "leo_eta" to "leo_algieba", "leo_algieba" to "leo_adhafera",
            "leo_adhafera" to "leo_rasalas", "leo_rasalas" to "leo_algenubi", "leo_algieba" to "leo_zosma",
            "leo_zosma" to "leo_denebola", "leo_denebola" to "leo_chertan", "leo_chertan" to "leo_regulus",
            "leo_zosma" to "leo_chertan",
        )),
        SkyConstellationDef("aur", "Auriga", "Возничий", listOf(
            "aur_capella" to "aur_menkalinan", "aur_menkalinan" to "aur_mahasim", "aur_mahasim" to "tau_elnath",
            "tau_elnath" to "aur_hassaleh", "aur_hassaleh" to "aur_zeta", "aur_zeta" to "aur_almaaz",
            "aur_almaaz" to "aur_capella", "aur_almaaz" to "aur_haedus", "aur_haedus" to "aur_zeta",
        )),
        SkyConstellationDef("peg", "Pegasus", "Пегас", listOf(
            "peg_markab" to "peg_scheat", "peg_scheat" to "and_alpheratz", "and_alpheratz" to "peg_algenib",
            "peg_algenib" to "peg_markab", "peg_scheat" to "peg_matar", "peg_markab" to "peg_homam",
            "peg_homam" to "peg_biham", "peg_biham" to "peg_enif",
        )),
        SkyConstellationDef("per", "Perseus", "Персей", listOf(
            "per_eta" to "per_gamma", "per_gamma" to "per_tau", "per_tau" to "per_eta",
            "per_tau" to "per_theta", "per_theta" to "per_iota", "per_iota" to "per_gamma",
            "per_gamma" to "per_mirfak", "per_mirfak" to "per_iota",
            "per_mirfak" to "per_delta", "per_delta" to "per_eps", "per_eps" to "per_xi", "per_xi" to "per_atik",
            "per_iota" to "per_kappa", "per_kappa" to "per_algol", "per_algol" to "per_rho",
        )),
        SkyConstellationDef("sco", "Scorpius", "Скорпион", listOf(
            "sco_graffias" to "sco_dschubba", "sco_dschubba" to "sco_pi", "sco_dschubba" to "sco_antares",
            "sco_antares" to "sco_tau", "sco_tau" to "sco_larawag", "sco_larawag" to "sco_wei",
            "sco_wei" to "sco_zeta", "sco_zeta" to "sco_sargas", "sco_sargas" to "sco_girtab", "sco_girtab" to "sco_shaula",
        )),
    )
}
