import java.io.File;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
       
        while (true) {
            System.out.print("$ ");
            String command = sc.nextLine();
            if (command.equals("exit")) {
                break;
            }
            if (command.startsWith("echo ")) {
                System.out.println(command.substring(5));
                continue;
            }
            if (command.equals("pwd")) {
            System.out.println(System.getProperty("user.dir"));
            continue;
        }
            
            if (command.startsWith("type ")) {
                String cmd = command.substring(5);

                 if (cmd.equals("echo") || cmd.equals("exit") || cmd.equals("type") || cmd.equals("pwd")) {
                    System.out.println(cmd + " is a shell builtin");
                    continue;
                }

                String path = System.getenv("PATH");
                String[] dirs = path.split(File.pathSeparator);

                boolean found = false;

                for (String dir : dirs) {
                    File file = new File(dir, cmd);

                    if (file.exists() && file.canExecute()) {
                        System.out.println(cmd + " is " + file.getAbsolutePath());
                        found = true;
                        break;
                    }
                }

                if (!found) {
                    System.out.println(cmd + ": not found");
                }

                continue;
            }

            String[] parts = command.split(" ");

            String path = System.getenv("PATH");
            String[] dirs = path.split(File.pathSeparator);

            boolean found = false;

            for (String dir : dirs) {
                File file = new File(dir, parts[0]);

                if (file.exists() && file.canExecute()) {
                    ProcessBuilder pb = new ProcessBuilder(parts);
                    pb.inheritIO();

                    Process p = pb.start();
                    p.waitFor();

                    found = true;
                    break;
                }
            }

            if (!found) {
                System.out.println(command + ": command not found");
            }
    }
}
}
