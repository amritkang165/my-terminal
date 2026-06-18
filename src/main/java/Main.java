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

            java.util.ArrayList<String> argsList = new java.util.ArrayList<>();

            

            StringBuilder current = new StringBuilder();

            boolean inSingleQuote = false;
            boolean inDoubleQuote = false;

            for (int i = 0; i < command.length(); i++) {
                char c = command.charAt(i);

                if (inDoubleQuote && c == '\\') {
                if (i + 1 < command.length()) {
                    char next = command.charAt(i + 1);

                    if (next == '"' || next == '\\') {
                        current.append(next);
                        i++;
                        continue;
                    }

                    current.append('\\');
                    continue;
                }
            }
                if (!inSingleQuote && !inDoubleQuote && c == '\\') {
                if (i + 1 < command.length()) {
                    current.append(command.charAt(i + 1));
                    i++;
                }
                continue;
            }

                if (c == '\'' && !inDoubleQuote) {
                    inSingleQuote = !inSingleQuote;
                    continue;
                }

                if (c == '"' && !inSingleQuote) {
                    inDoubleQuote = !inDoubleQuote;
                    continue;
                }

                if (Character.isWhitespace(c) && !inSingleQuote && !inDoubleQuote) {
                    if (current.length() > 0) {
                        argsList.add(current.toString());
                        current.setLength(0);
                    }
                } else {
                    current.append(c);
                }
            }

            if (current.length() > 0) {
                argsList.add(current.toString());
            }

            String redirectFile = null;

            for (int i = 0; i < argsList.size(); i++) {
                if (argsList.get(i).equals(">") || argsList.get(i).equals("1>")) {
                    redirectFile = argsList.get(i + 1);

                    argsList.remove(i + 1);
                    argsList.remove(i);

                    break;
                }
            }

            String[] parts = argsList.toArray(new String[0]);

            String path = System.getenv("PATH");
            String[] dirs = path.split(File.pathSeparator);

            boolean found = false;

            for (String dir : dirs) {
                File file = new File(dir, parts[0]);

                if (file.exists() && file.canExecute()) {
                    ProcessBuilder pb = new ProcessBuilder(parts);
                    pb.directory(new File(currentDir));

                    if (redirectFile != null) {
                        File out;

                        if (new File(redirectFile).isAbsolute()) {
                            out = new File(redirectFile);
                        } else {
                            out = new File(currentDir, redirectFile);
                        }

                        pb.redirectOutput(out);
                        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                    } else {
                        pb.inheritIO();
                    }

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
