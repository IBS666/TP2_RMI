import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.Scanner;

class Client {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 1234;

    private WordGuess stub;
    private String username;
    private Scanner scanner;
    private boolean connected;

    public Client(String username) {
        this.username = username;
        this.scanner = new Scanner(System.in);
        this.connected = false;
    }

    public void start() {
        try {
            Registry registry = LocateRegistry.getRegistry(SERVER_HOST, SERVER_PORT);
            stub = (WordGuess) registry.lookup("WordGuessImpl");

            connected = true;
            System.out.println("Connecte au serveur RMI");

            stub.registerPlayer(username);
            System.out.println("Joueur " + username + " enregistre");

            System.out.println("\nMatrice initiale:");
            System.out.println(stub.getMatrix());

            new Thread(this::listenToServer).start();
            runUserInputLoop();

        } catch (Exception e) {
            System.err.println("Erreur connexion: " + e.getMessage());
            e.printStackTrace();
        } finally {
            close();
        }
    }

    private void listenToServer() {
        try {
            int lastRound = -1;
            String lastScores = "";
            String lastMatrix = "";

            while (connected) {
                if (stub == null) break;

                // Utiliser uniquement les méthodes de l'interface WordGuess
                int currentRound = stub.getCurrentRound();

                if (currentRound != lastRound && currentRound >= 0 && currentRound < 10) {
                    lastRound = currentRound;
                    String hint = stub.getCurrentHint();
                    System.out.print("\nTapez vos propositions de mots (10 lettres) | Indice : " + hint + " : ");
                }

                String currentScores = stub.getScores();
                if (!currentScores.equals(lastScores)) {
                    lastScores = currentScores;
                }

                String currentMatrix = stub.getMatrix();
                if (!currentMatrix.equals(lastMatrix)) {
                    lastMatrix = currentMatrix;
                    System.out.println("\n=== Mise a jour ===");
                    System.out.println("Scores: " + currentScores);
                    System.out.println("\nMatrice:");
                    System.out.println(currentMatrix);
                }

                if (!stub.isGameRunning() && currentRound >= 10) {
                    System.out.println("\n=== FIN DE PARTIE ===");
                    System.out.println("Scores finaux: " + stub.getScores());
                    System.out.println("\nMatrice finale:");
                    System.out.println(stub.getMatrix());
                    connected = false;
                    break;
                }

                Thread.sleep(500);
            }
        } catch (Exception e) {
            if (connected) {
                System.err.println("Erreur lecture serveur: " + e.getMessage());
            }
        }
    }

    private void runUserInputLoop() {
        while (connected && scanner.hasNextLine()) {
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("quit")) {
                break;
            }

            if (input.length() == 10) {
                try {
                    stub.proposeWord(username, input);
                    System.out.println("Proposition envoyee: " + input);
                } catch (Exception e) {
                    System.err.println("Erreur envoi: " + e.getMessage());
                }
            } else if (input.length() > 0) {
                System.out.println("Le mot doit faire exactement 10 lettres!");
            }
        }
    }

    private void close() {
        connected = false;
        scanner.close();
        System.out.println("Deconnecte");
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Usage: java Client <pseudo>");
            return;
        }

        String username = args[0];
        new Client(username).start();
    }
}