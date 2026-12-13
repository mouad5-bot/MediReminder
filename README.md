# MediReminder

Application Android de rappel de médicaments, écrite en Java avec des layouts XML.

## Résumé

MediReminder affiche un tableau de bord simple : le nom de l’application, le bouton **Add Reminder**, et la liste des rappels (nom du médicament, heure, jours de répétition). S’il n’y a aucun rappel, un écran vide est affiché.

Quand l’heure choisie arrive, l’application envoie une notification. Le rappel est ensuite reprogrammé pour la prochaine journée sélectionnée. Les rappels sont enregistrés sur l’appareil, donc ils restent après la fermeture de l’application et après un redémarrage du téléphone.

## Notification

La notification est créée dans `ReminderReceiver` avec les classes demandées :

- `Notification`
- `NotificationManager`
- `NotificationCompat`
- `NotificationChannel`

`ReminderScheduler` pose une alarme avec `AlarmManager`. À l’heure prévue, `ReminderReceiver` affiche la notification. `BootReceiver` reprogramme les alarmes après le démarrage du téléphone.

## Tester

1. Lancer l’application et accepter la permission de notification.
2. Ajouter un rappel pour dans une ou deux minutes, avec le jour d’aujourd’hui coché.
3. Sur Android 12 ou plus, accepter aussi les alarmes exactes si le dialogue s’affiche.
4. Quitter l’application et attendre l’heure choisie.

La notification affiche le nom du médicament. Supprimer un rappel annule son alarme.
