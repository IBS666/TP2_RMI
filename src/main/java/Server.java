import java.rmi.registry.Registry;
import java.rmi.registry.LocateRegistry;

class Server {
    public static void main(String[] args) {
        try {
            WordGuessImpl wordGuess = new WordGuessImpl();
            Registry registry = LocateRegistry.createRegistry(1234);
            registry.rebind("WordGuessImpl", wordGuess);

            System.out.println("Serveur RMI demarre sur le port 1234");
            System.out.println("En attente de connexions clients...");

            Thread.sleep(10000);
            System.out.println("\nDemarrage de la partie...\n");

            wordGuess.startGame();

        } catch (Exception e) {
            System.err.println("Erreur serveur: " + e.getMessage());
            e.printStackTrace();
        }
    }
}