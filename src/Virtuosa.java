import java.util.Scanner;
import java.io.File;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.List;
import java.io.FileWriter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Virtuosa
{
    public static void main(String[] args)
    {
        Scanner input = new Scanner(System.in);
        File audios = new File("Audios");
        File[] songFiles = audios.listFiles();
        String[] songNames = audios.list();
        int[] songLengths = new int[songNames.length];
        double[] songWeights = new double[songNames.length];
        boolean allowConsecs = false, allowContinue = false;
        double inputDouble = 0.0;
        String inputString = "";
        int secondsPassed = 0;
        AtomicReference<String> threadString = new AtomicReference<>("");
        AtomicBoolean skip = new AtomicBoolean(false);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        long nextTick = System.nanoTime();

        for (int i = 0; i < songNames.length; i++) {
            songLengths[i] = (int) getDuration(songFiles[i]);
        }
        try {
            List<String> settings = Files.readAllLines(Paths.get("Settings"));
            if (settings.size() == songNames.length + 1) {
                System.out.println("Would you like to immediately hop into your playlist based on previous settings? Enter Y or Yes to confirm and anything else to change your settings");
                inputString = input.nextLine();
                allowContinue = inputString.strip().equalsIgnoreCase("y") || inputString.strip().equalsIgnoreCase("yes");
            }
            if (allowContinue) {
                for (int i = 0; i < settings.size() - 1; i++) {
                    songWeights[i] = Double.parseDouble(settings.get(i).strip());
                }
                allowConsecs = settings.get(settings.size() - 1).strip().equalsIgnoreCase("true");
                System.out.print("\033[1F\033[2K");
                System.out.flush();
            } else {
                System.out.println("Enter the weights of the songs to choose how likely you'd like for each song to play");
                for (int i = 0; i < songNames.length; i++) {
                    System.out.print(songNames[i] + " - " + PlaylistManager.minuteConverter(songLengths[i]) + " has a weight of ");
                    inputDouble = input.nextDouble();
                    songWeights[i] = inputDouble;
                }
                input.nextLine();
                System.out.println("\nDo you want to allow consecutive songs? Enter Y or Yes to confirm");
                inputString = input.nextLine();
                allowConsecs = inputString.equalsIgnoreCase("y");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        try (FileWriter myWriter = new FileWriter("Settings")){
            for (int i = 0; i < songWeights.length; i++) {
                myWriter.write(songWeights[i] + "\n");
            }
            myWriter.write(Boolean.toString(allowConsecs));
        } catch (IOException e) {
            e.printStackTrace();
        }
        PlaylistManager playlistManager = new PlaylistManager(songLengths, songWeights, allowConsecs);
        System.out.print("\033[H\033[2J");
        System.out.flush();
        playlistManager.sumChances();  
        Clip clip = null;
        System.out.println("Press only Enter to skip to the next song, and type \"p\" or \"pause\" to pause the current song and \"s\" or \"stop\" to stop the program\nWhen paused, press Enter to continue the song");
        PlaylistManager.printDivider(36);
        executor.submit(() -> {
            threadString.set(input.nextLine());
            skip.set(true);
        });
        while (!inputString.strip().equalsIgnoreCase("s") && !inputString.strip().equalsIgnoreCase("stop")) {
            if (!inputString.strip().equalsIgnoreCase("p") && !inputString.strip().equalsIgnoreCase("pause")) {
                playlistManager.rollSong();
                secondsPassed = 0;
                try {
                    AudioInputStream audioStream = AudioSystem.getAudioInputStream(songFiles[playlistManager.returnSongIndex()]);
                    clip = AudioSystem.getClip();
                    clip.open(audioStream);
                    clip.start();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                clip.start();
            }
            nextTick = System.nanoTime() + 1_000_000_000L;
            System.out.println("Now playing: " + songNames[playlistManager.returnSongIndex()]);
            PlaylistManager.printDivider(36);
            System.out.println();
            while (secondsPassed < playlistManager.returnSongLength() && !skip.get()) {
                if (System.nanoTime() >= nextTick) {
                    playlistManager.createUI(secondsPassed);
                    secondsPassed++;
                    nextTick += 1_000_000_000L;
                }
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            if (skip.get()) {
                System.out.print("\033[1F\033[2K");
                System.out.flush();
                skip.set(false);
                executor.submit(() -> {
                    threadString.set(input.nextLine());
                    skip.set(true);
                });
            } else {
                inputString = "";
            }
            inputString = threadString.get();
            if (!inputString.strip().equalsIgnoreCase("p") && !inputString.strip().equalsIgnoreCase("pause")) {
                clip.close();
            } else {
                clip.stop();
                while (!skip.get()) {
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                skip.set(false);
                executor.submit(() -> {
                    threadString.set(input.nextLine());
                    skip.set(true);
                });     
                System.out.print("\033[1F\033[2K");
                System.out.flush();           
            }
            System.out.print("\033[1F\033[2K");
            System.out.flush();
            System.out.print("\033[1F\033[2K");
            System.out.flush();
            System.out.print("\033[1F\033[2K");
            System.out.flush();
        }
        input.close();
    }
    
    public static double getDuration(File file) {
        try (AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(file)) {
            AudioFormat format = audioInputStream.getFormat();
            long frames = audioInputStream.getFrameLength();
            return (frames + 0.0) / format.getFrameRate();
        } catch (UnsupportedAudioFileException | IOException e) {
            e.printStackTrace();
            return -1;
        }
    }
}