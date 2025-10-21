import java.rmi.Remote;
import java.rmi.RemoteException;

public interface WordGuess extends Remote {
    /**
     * Récupère la matrice actuelle pour un client
     */
    String getMatrix() throws RemoteException;

    /**
     * Reçoit le pseudo du joueur
     */
    void registerPlayer(String pseudo) throws RemoteException;

    /**
     * Propose un mot pour une ligne active
     */
    void proposeWord(String pseudo, String word) throws RemoteException;

    /**
     * Récupère les scores mis à jour
     */
    String getScores() throws RemoteException;

    /**
     * Récupère l'indice de la manche courante
     */
    String getCurrentHint() throws RemoteException;

    /**
     * Récupère le numéro de la manche courante
     */
    int getCurrentRound() throws RemoteException;

    /**
     * Vérifie si le jeu est en cours
     */
    boolean isGameRunning() throws RemoteException;
}