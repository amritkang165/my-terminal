import java.io.File;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String currentDir = System.getProperty("user.dir");
       
        while (true) {
            System.out.print("$ ");
            String command = sc.nextLine();
            if (command.equals("exit")) {
                break;
            }
            if (command.startsWith("cd ")) {
            String dir = command.substring(3);

            if (dir.equals("~")) {
            currentDir = System.getenv("HOME");
            continue;
        }

            File target;

            if (dir.startsWith("/")) {
                target = new File(dir);
            } else {
                target = new File(currentDir, dir);
            }

            if (target.exists() && target.isDirectory()) {
                currentDir = target.getCanonicalPath();
            } else {
                System.out.println("cd: " + dir + ": No such file or directory");
            }

            continue;
        
        }
            if (command.equals("pwd")) {
            System.out.println(currentDir);
            continue;
        }
        
            
            if (command.startsWith("type ")) {
                String cmd = command.substring(5);

                if (cmd.equals("echo") || cmd.equals("exit") || cmd.equals("type") || cmd.equals("pwd") || cmd.equals("cd")) {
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
                    pb.directory(new File(currentDir));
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
