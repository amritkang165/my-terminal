import java.io.File;
import java.util.Scanner;

public class Main {

    static void reapJobs(java.util.ArrayList<Job> jobs) {
        java.util.ArrayList<Job> completed = new java.util.ArrayList<>();

        for (int i = 0; i < jobs.size(); i++) {
            Job job = jobs.get(i);

            try {
                job.process.exitValue();

                if (!job.notified) {
                    char marker = ' ';
                    if (i == jobs.size() - 1) {
                        marker = '+';
                    } else if (i == jobs.size() - 2) {
                        marker = '-';
                    }

                    System.out.printf("[%d]%c  %-24s%s%n",
                            job.id,
                            marker,
                            "Done",
                            job.command.replaceFirst("\\s*&\\s*$", ""));
                }

                completed.add(job);

            } catch (IllegalThreadStateException ignored) {
            }
        }

        jobs.removeAll(completed);
    }

    static class Job {
        int id;
        Process process;
        String command;
        boolean notified;

        Job(int id, Process process, String command) {
            this.id = id;
            this.process = process;
            this.command = command;
            this.notified = false;
        }
    }

    static int getNextJobId(java.util.ArrayList<Job> jobs) {
        int id = 1;

        while (true) {
            boolean used = false;

            for (Job job : jobs) {
                if (job.id == id) {
                    used = true;
                    break;
                }
            }

            if (!used) {
                return id;
            }

            id++;
        }
    }

    static boolean isBuiltin(String cmd) {
        return cmd.equals("echo")
                || cmd.equals("exit")
                || cmd.equals("type")
                || cmd.equals("pwd")
                || cmd.equals("cd")
                || cmd.equals("jobs");
    }

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String currentDir = System.getProperty("user.dir");

        java.util.ArrayList<Job> jobs = new java.util.ArrayList<>();

        while (true) {
            reapJobs(jobs);

            System.out.print("$ ");

            String command = sc.nextLine();

            if (command.contains("|")) {

                String[] cmds = command.split("\\|", 2);

                String left = cmds[0].trim();
                String right = cmds[1].trim();

                if (left.startsWith("echo ")) {

                    String output = left.substring(5) + "\n";

                    ProcessBuilder pb =
                            new ProcessBuilder(right.split("\\s+"));

                    pb.directory(new File(currentDir));
                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                    pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);

                    Process p = pb.start();

                    p.getOutputStream().write(output.getBytes());
                    p.getOutputStream().flush();
                    p.getOutputStream().close();

                    p.waitFor();

                    continue;
                }

                if (right.startsWith("type ")) {

                    String cmd = right.substring(5);

                    if (isBuiltin(cmd)) {
                        System.out.println(cmd + " is a shell builtin");
                    } else {

                        String path = System.getenv("PATH");
                        String[] dirs = path.split(File.pathSeparator);

                        boolean found = false;

                        for (String dir : dirs) {
                            File file = new File(dir, cmd);

                            if (file.exists() && file.canExecute()) {
                                System.out.println(
                                        cmd + " is " + file.getAbsolutePath()
                                );
                                found = true;
                                break;
                            }
                        }

                        if (!found) {
                            System.out.println(cmd + ": not found");
                        }
                    }

                    continue;
                }

                String[] leftParts = left.split("\\s+");
                String[] rightParts = right.split("\\s+");

                ProcessBuilder pb1 = new ProcessBuilder(leftParts);
                pb1.directory(new File(currentDir));
                pb1.redirectError(ProcessBuilder.Redirect.INHERIT);

                ProcessBuilder pb2 = new ProcessBuilder(rightParts);
                pb2.directory(new File(currentDir));
                pb2.redirectError(ProcessBuilder.Redirect.INHERIT);
                pb2.redirectOutput(ProcessBuilder.Redirect.INHERIT);

                java.util.List<Process> processes =
                        ProcessBuilder.startPipeline(
                                java.util.List.of(pb1, pb2)
                        );

                processes.get(processes.size() - 1).waitFor();

                continue;
            }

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
                    System.out.println(
                            "cd: " + dir + ": No such file or directory"
                    );
                }

                continue;
            }

            if (command.equals("pwd")) {
                System.out.println(currentDir);
                continue;
            }

            if (command.equals("jobs")) {

                for (int i = 0; i < jobs.size(); i++) {

                    Job job = jobs.get(i);

                    char marker = ' ';

                    if (i == jobs.size() - 1) {
                        marker = '+';
                    } else if (i == jobs.size() - 2) {
                        marker = '-';
                    }

                    boolean done;

                    try {
                        job.process.exitValue();
                        done = true;
                    } catch (IllegalThreadStateException e) {
                        done = false;
                    }

                    if (done) {
                        job.notified = true;
                    }

                    System.out.printf(
                            "[%d]%c  %-24s%s%n",
                            job.id,
                            marker,
                            done ? "Done" : "Running",
                            done
                                    ? job.command.replaceFirst(
                                            "\\s*&\\s*$",
                                            ""
                                    )
                                    : job.command
                    );
                }

                continue;
            }

            if (command.startsWith("type ")) {

                String cmd = command.substring(5);

                if (isBuiltin(cmd)) {
                    System.out.println(cmd + " is a shell builtin");
                    continue;
                }

                String path = System.getenv("PATH");
                String[] dirs = path.split(File.pathSeparator);

                boolean found = false;

                for (String dir : dirs) {

                    File file = new File(dir, cmd);

                    if (file.exists() && file.canExecute()) {

                        System.out.println(
                                cmd + " is " + file.getAbsolutePath()
                        );

                        found = true;
                        break;
                    }
                }

                if (!found) {
                    System.out.println(cmd + ": not found");
                }

                continue;
            }

            java.util.ArrayList<String> argsList =
                    new java.util.ArrayList<>();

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

                if (!inSingleQuote
                        && !inDoubleQuote
                        && c == '\\') {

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

                if (Character.isWhitespace(c)
                        && !inSingleQuote
                        && !inDoubleQuote) {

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

            boolean background =
                    command.trim().endsWith("&");

            if (background && !argsList.isEmpty()) {

                String last =
                        argsList.get(argsList.size() - 1);

                if (last.equals("&")) {

                    argsList.remove(
                            argsList.size() - 1
                    );

                } else if (last.endsWith("&")) {

                    last =
                            last.substring(
                                    0,
                                    last.length() - 1
                            );

                    if (last.isEmpty()) {
                        argsList.remove(
                                argsList.size() - 1
                        );
                    } else {
                        argsList.set(
                                argsList.size() - 1,
                                last
                        );
                    }
                }
            }
            
            String stdoutFile = null;
            String stderrFile = null;

            boolean appendStdout = false;
            boolean appendStderr = false;

            for (int i = 0; i < argsList.size(); i++) {

                String arg = argsList.get(i);

                if (arg.equals(">") || arg.equals("1>")) {

                    stdoutFile = argsList.get(i + 1);
                    appendStdout = false;

                    argsList.remove(i + 1);
                    argsList.remove(i);

                    i--;

                } else if (arg.equals(">>")
                        || arg.equals("1>>")) {

                    stdoutFile = argsList.get(i + 1);
                    appendStdout = true;

                    argsList.remove(i + 1);
                    argsList.remove(i);

                    i--;

                } else if (arg.equals("2>")) {

                    stderrFile = argsList.get(i + 1);
                    appendStderr = false;

                    argsList.remove(i + 1);
                    argsList.remove(i);

                    i--;

                } else if (arg.equals("2>>")) {

                    stderrFile = argsList.get(i + 1);
                    appendStderr = true;

                    argsList.remove(i + 1);
                    argsList.remove(i);

                    i--;
                }
            }

            String[] parts =
                    argsList.toArray(new String[0]);

            if (parts.length == 0) {
                continue;
            }

            String path = System.getenv("PATH");
            String[] dirs =
                    path.split(File.pathSeparator);

            boolean found = false;

            for (String dir : dirs) {

                File file = new File(dir, parts[0]);

                if (file.exists() && file.canExecute()) {

                    ProcessBuilder pb =
                            new ProcessBuilder(parts);

                    pb.directory(new File(currentDir));

                    if (stdoutFile != null) {

                        File out = new File(stdoutFile);

                        if (!out.isAbsolute()) {
                            out =
                                    new File(
                                            currentDir,
                                            stdoutFile
                                    );
                        }

                        if (appendStdout) {

                            pb.redirectOutput(
                                    ProcessBuilder.Redirect
                                            .appendTo(out)
                            );

                        } else {

                            pb.redirectOutput(out);
                        }

                    } else {

                        pb.redirectOutput(
                                ProcessBuilder.Redirect
                                        .INHERIT
                        );
                    }

                    if (stderrFile != null) {

                        File err = new File(stderrFile);

                        if (!err.isAbsolute()) {
                            err =
                                    new File(
                                            currentDir,
                                            stderrFile
                                    );
                        }

                        if (appendStderr) {

                            pb.redirectError(
                                    ProcessBuilder.Redirect
                                            .appendTo(err)
                            );

                        } else {

                            pb.redirectError(err);
                        }

                    } else {

                        pb.redirectError(
                                ProcessBuilder.Redirect
                                        .INHERIT
                        );
                    }

                    Process p = pb.start();

                    if (background) {

                        Job job =
                                new Job(
                                        getNextJobId(jobs),
                                        p,
                                        command
                                );

                        jobs.add(job);

                        System.out.println(
                                "[" + job.id + "] "
                                        + p.pid()
                        );

                    } else {

                        p.waitFor();
                    }

                    found = true;
                    break;
                }
            }

            if (!found) {
                System.out.println(
                        command + ": command not found"
                );
            }
        }
    }
}
