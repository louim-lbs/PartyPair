package fr.boitedefete

/**
 * Reglages techniques, communs a toutes les installations.
 *
 * Les adresses des enceintes sont demandees au premier lancement et conservees
 * sur le telephone (voir Settings.kt).
 */
object Config {

    /** Duree minimale d'affichage d'une etape, pour qu'elle soit lisible. */
    const val STEP_VISIBLE_MS = 600L

    /** Delai entre l'ecriture sur la secondaire et sur la principale. */
    const val INTER_WRITE_DELAY_MS = 250L

    /**
     * Temps maximal laisse aux enceintes pour etablir la liaison stereo.
     * L'enceinte signale quand la liaison tient : on n'attend tout ce temps
     * que si elle ne le dit pas.
     */
    const val LINK_SETTLE_MS = 4_000L

    /** Delai avant de demander si la liaison stereo tient. */
    const val LINK_MIN_MS = 1_200L

    /** Repit une fois la liaison annoncee, avant de solliciter les enceintes. */
    const val LINK_GRACE_MS = 400L

    /** Delai maximal pour ouvrir une connexion BLE a une enceinte. */
    const val CONNECT_TIMEOUT_MS = 15_000L

    /**
     * Delai maximal pour qu'une enceinte reponde apres sa sortie de veille.
     * Une enceinte endormie accepte la connexion bien avant d'etre operationnelle.
     */
    const val READY_TIMEOUT_MS = 20_000L

    /** Delai d'attente de la connexion audio de l'enceinte principale. */
    const val AUDIO_TIMEOUT_MS = 25_000L

    /** Tentatives de connexion avant d'abandonner. */
    const val CONNECT_ATTEMPTS = 2

    /** Delai maximal pour relever le volume avant le fondu. */
    const val VOLUME_READ_MS = 800L

    /** Paliers du fondu sonore avant la mise en veille. */
    const val FADE_STEPS = 20
    const val FADE_STEP_MS = 90L

    /** Repit avant de restituer le volume du telephone, une fois l'enceinte eteinte. */
    const val RESTORE_DELAY_MS = 2_500L

    /** Paliers de la montee du volume au reveil, pour eviter un claquement. */
    const val FADE_IN_STEPS = 6
    const val FADE_IN_STEP_MS = 120L

    /** Delai pour interroger Android sur ses connexions audio. */
    const val PROBE_TIMEOUT_MS = 4_000L

    /** Duree maximale d'attente du retour du Bluetooth apres le mode sommeil. */
    const val BLUETOOTH_WAIT_MS = 180_000L

    /** Repit laisse a la pile Bluetooth une fois rallumee. */
    const val BLUETOOTH_SETTLE_MS = 8_000L

    /** Decompte avant l'ouverture de l'application musicale, en secondes. */
    const val MUSIC_COUNTDOWN_SECONDS = 5
}
