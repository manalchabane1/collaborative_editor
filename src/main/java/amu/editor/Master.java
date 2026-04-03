package amu.editor;

public class Master {

    // Numéro de séquence pour ordonner les opérations
    private int sequenceNumber;

    public Master() {
        this.sequenceNumber = 0;
    }

    /**
     * Traite une opération reçue (directement depuis un client local,
     * ou via PROP depuis un serveur pair).
     * Applique l'opération localement, puis la diffuse à tous les pairs.
     */
    public synchronized void processOperation(String operation) {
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