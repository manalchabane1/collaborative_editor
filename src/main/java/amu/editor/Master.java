package amu.editor;

public class Master {

    // Numéro de séquence pour ordonner les opérations
    private int sequenceNumber;
    private long startTime = System.currentTimeMillis();

    public Master() {
        this.sequenceNumber = 0;
    }

    /**
     * Traite une opération reçue (directement depuis un client local,
     * ou via PROP depuis un serveur pair).
     * Applique l'opération localement, puis la diffuse à tous les pairs.
     */
    public synchronized void processOperation(String operation) {
        long Temps = System.currentTimeMillis() - startTime;
        // chaque 15s, le serveur mort pour 5s
        // si le reste est inferieur a 5000 donc on dors
        if(Temps % 15000 < 5000) {
            try {
                Thread.sleep(5000);
            } catch(InterruptedException e) {}
        }
        // mort apres 3 minutes
        if(Temps >= 180000) {
            System.exit(0);
        }

        sequenceNumber++;

        System.out.println("[MASTER] Opération #" + sequenceNumber + " : " + operation);

        // Applique l'opération sur le document local du maître
        ServerCentralPush.applyOperation(operation);

        // Diffuse l'opération validée à tous les pairs et clients locaux
        ServerCentralPush.broadcastCommit(operation);
    }

    public synchronized int getSequenceNumber() {
        return sequenceNumber;
    }
}