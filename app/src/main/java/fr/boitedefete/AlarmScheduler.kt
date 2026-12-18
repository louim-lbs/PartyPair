package fr.boitedefete

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Declenche les enceintes juste avant l'alarme du telephone.
 *
 * Android expose la prochaine alarme programmee, quelle que soit l'application
 * qui l'a posee : la question des alarmes multiples se resout d'elle-meme,
 * puisque seule la suivante compte. Un changement d'alarme est signale, ce qui
 * permet de se reprogrammer.
 */
object AlarmScheduler {

    private const val REQUEST_CODE = 4201

    /** Ce que le reveil fera, tel qu'on peut l'afficher. */
    sealed interface Plan {
        /** Option coupee, ou enceintes pas encore choisies. */
        data object Off : Plan

        /** Android refuse les alarmes exactes tant qu'on ne l'a pas autorise. */
        data object NeedsPermission : Plan

        /** Aucune alarme programmee sur le telephone. */
        data object NoAlarm : Plan

        /**
         * La prochaine alarme tombe hors de la plage : elle ne declenche rien,
         * et Android ne dit rien des suivantes tant qu'elle n'est pas passee.
         */
        data class OutsideWindow(val alarmAt: Long) : Plan

        /** Allumage programme a [wakeAt], pour l'alarme de [alarmAt]. */
        data class Armed(val wakeAt: Long, val alarmAt: Long) : Plan
    }

    /**
     * Calcule le prochain allumage, sans rien programmer.
     *
     * L'ecran et la programmation partagent ce calcul : ce qui est affiche est
     * exactement ce qui se produira.
     */
    fun plan(context: Context): Plan {
        val settings = Settings(context)
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return Plan.Off
        if (!settings.alarmEnabled || !settings.isConfigured) return Plan.Off
        if (!canScheduleExact(manager)) return Plan.NeedsPermission

        val alarmAt = manager.nextAlarmClock?.triggerTime ?: return Plan.NoAlarm
        if (!inMorningWindow(alarmAt, settings)) return Plan.OutsideWindow(alarmAt)

        val lead = TimeUnit.MINUTES.toMillis(settings.alarmLeadMinutes.toLong())
        return Plan.Armed(alarmAt - lead, alarmAt)
    }

    fun reschedule(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancel(context, manager)

        val plan = plan(context) as? Plan.Armed ?: return
        // Heure deja passee : l'allumage de cette alarme a eu lieu, ou elle a
        // ete posee trop tard. Reprogrammer maintenant rallumerait en boucle.
        if (plan.wakeAt <= System.currentTimeMillis()) return
        runCatching {
            manager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                plan.wakeAt,
                pendingIntent(context)
            )
        }
    }

    fun cancel(context: Context, manager: AlarmManager? = null) {
        val am = manager
            ?: context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return
        runCatching { am.cancel(pendingIntent(context)) }
    }

    /**
     * Vrai si l'alarme tombe dans la plage retenue comme etant celle du reveil.
     *
     * Une plage a cheval sur minuit, par exemple 22h a 6h, est acceptee.
     */
    internal fun inMorningWindow(triggerTime: Long, settings: Settings): Boolean {
        val hour = Calendar.getInstance()
            .apply { timeInMillis = triggerTime }
            .get(Calendar.HOUR_OF_DAY)
        val from = settings.alarmFromHour
        val to = settings.alarmToHour
        return if (from <= to) hour in from..to else hour >= from || hour <= to
    }

    /** Heure de la prochaine alarme du telephone, ou null s'il n'y en a pas. */
    fun nextAlarmTime(context: Context): Long? {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        return manager?.nextAlarmClock?.triggerTime
    }

    fun canScheduleExact(manager: AlarmManager): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()

    fun canScheduleExact(context: Context): Boolean {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false
        return canScheduleExact(manager)
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION_WAKE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/**
 * Recoit le declenchement, ainsi que les evenements qui obligent a
 * reprogrammer : changement d'alarme du telephone et redemarrage.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_SLEEP -> {
                // Le service decide s'il faut laisser finir le morceau : cette
                // attente n'a pas sa place dans un recepteur de diffusion.
                SleepTimer.stopTicking(context)
                PartyService.start(context, PartyService.ACTION_SLEEP_DUE)
            }
            ACTION_STOP_NOW -> {
                SleepTimer.cancel(context)
                PartyService.start(context, PartyService.ACTION_POWER_OFF)
            }
            ACTION_CANCEL_SLEEP -> SleepTimer.cancel(context)
            ACTION_SLEEP_TICK -> SleepTimer.refresh(context)
            ACTION_WAKE -> {
                // Passer par l'activite de declenchement plutot que par le
                // service : elle seule pourra ouvrir le lecteur le moment venu.
                // Le service reste le repli si le systeme refuse l'activite.
                val launched = runCatching {
                    context.startActivity(
                        Intent(context, TriggerActivity::class.java)
                            .setAction(PartyService.ACTION_WAKE)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    true
                }.getOrDefault(false)
                if (!launched) PartyService.start(context, PartyService.ACTION_WAKE)
                // Preparer la suivante des maintenant.
                AlarmScheduler.reschedule(context)
            }
            else -> AlarmScheduler.reschedule(context)
        }
    }

    companion object {
        const val ACTION_WAKE = "fr.boitedefete.action.ALARM_WAKE"
        const val ACTION_SLEEP = "fr.boitedefete.action.ALARM_SLEEP"
        const val ACTION_CANCEL_SLEEP = "fr.boitedefete.action.CANCEL_SLEEP"
        const val ACTION_STOP_NOW = "fr.boitedefete.action.STOP_NOW"
        const val ACTION_SLEEP_TICK = "fr.boitedefete.action.SLEEP_TICK"
    }
}
