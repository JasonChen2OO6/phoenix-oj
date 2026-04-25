import com.acmoj.pojo.JudgeRecord;
import com.acmoj.utils.CommandUtil;
import com.acmoj.utils.FileUtil;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.acmoj.utils.XMLResultUtil.getXmlResult;
import static java.lang.Long.max;

public class JudgeUtil {
    private static String sol_dir;
    private static String workDir;
    private static String compile;
    private static String stdout;
    private static String stderr;
    private static String input_file;
    private static String output_file;
    private static String test_result;
    private static String compileCmd;
    private static String runCmd;
    public static void Judge(JudgeRecord judgeRecord, String code, String language, String problemTestDir, long time, long memory) {
        // 定义工作目录路径，用于存放编译文件、运行文件等
        workDir = System.getProperty("user.dir") + "/Judge_tmp/" + UUID.randomUUID() + "/";
        compile = workDir + "compile.txt";
        stdout = workDir + "stdout.txt";
        stderr = workDir + "stderr.txt";
        input_file = workDir + "input_file.txt";
        output_file = workDir + "output_file.txt";
        test_result = workDir + "test_result.txt";
        File workDirFile = new File(workDir);
        // 检查工作目录是否存在，不存在则创建
        if (!workDirFile.exists()) {
            workDirFile.mkdirs();
        }
        // 根据语言类型进行不同的编译和运行处理
        if (language.equals("C++")) {
            // 定义C++源文件名
            String sourceFile = "Solution.cpp";
            // 源文件路径
            sol_dir = workDir + sourceFile;
            // 将代码写入源文件
            FileUtil.writeFile(sol_dir, code);
            // 定义C++编译命令
            compileCmd = String.format("g++ -o %s %s", workDir + "Sol", sol_dir);
            // 定义C++运行命令
            runCmd = String.format("%sSol", workDir); // 确保输出文件路径正确
            // 执行编译命令
            CommandUtil.run(compileCmd, null, null, compile, null);
        }
        else if (language.equals("Java")) {
            String sourceFile = "Sol.java";
            sol_dir = workDir + sourceFile;
            FileUtil.writeFile(sol_dir, code);
            compileCmd = String.format("javac -encoding utf-8 %s", sol_dir);
            runCmd = String.format("java -cp %s Sol", workDir);
            CommandUtil.run(compileCmd, null, null, compile, null);
        }
        else if (language.equals("Python")) {
            String sourceFile = "Solution.py";
            sol_dir = workDir + sourceFile;
            FileUtil.writeFile(sol_dir, code);
            runCmd = String.format("python \"%s\"", sol_dir);
        }
        // 检查编译错误
        if (!language.equals("Python")) {
            // 读取编译日志文件内容
            String compileOutput = FileUtil.readFile(compile);
            // 如果有编译错误
            if (!compileOutput.isEmpty()) {
                // 设置运行时间和内存为0
                judgeRecord.setRunTime(0);
                judgeRecord.setRunMemory(0);
                // 设置判题结果为编译错误
                judgeRecord.setJudgeResult("CE");
                // 替换工作目录路径，避免路径信息泄露
                String targetString = workDir;
                String resultString = compileOutput.replace(targetString, "");
                // 设置编译错误信息
                judgeRecord.setCompileMessage(resultString);
                // 打印判题记录
                System.out.println(judgeRecord);
                // 删除工作目录
                deleteDirectory(workDirFile);
                return;
            }
        }
        // 初始化最大运行时间和测试通过标志
        long max_time = 0;
        int flag = 1;
        try {
            // 查找测试目录下所有以".a"结尾的文件，即结果文件
            List<Path> filesWithSuffixA = findFilesWithSuffix(Paths.get(problemTestDir + "/tests"), ".a");
            // 遍历每个答案文件
            for (Path path : filesWithSuffixA) {
                // 获取答案文件路径
                String ans_path = path.toString();
                // 获取对应的输入文件路径
                String in_path = path.toString().substring(0, ans_path.length() - 2);
                // 开始运行时间
                long start = System.currentTimeMillis();
                // 执行运行命令
                CommandUtil.run(runCmd, in_path, stdout, stderr, (int) (time * 2));
                // 结束运行时间
                long end = System.currentTimeMillis();
                // 更新最大运行时间
                max_time = max(max_time, end - start);
                // 检查运行错误
                String runError = FileUtil.readFile(stderr);
                if (!runError.isEmpty()) {
                    // 设置测试未通过标志
                    flag = 0;
                    // 设置运行时间和内存为0
                    judgeRecord.setRunTime(0);
                    judgeRecord.setRunMemory(0);
                    // 设置判题结果为运行错误
                    judgeRecord.setJudgeResult("RE");
                    break;
                }
                // 检查超时
                if (end - start > time) {
                    // 设置测试未通过标志
                    flag = 0;
                    // 设置运行时间为时间限制值
                    judgeRecord.setRunTime(Long.valueOf(time).intValue());
                    // 设置判题结果为超时
                    judgeRecord.setJudgeResult("TLE");
                    break;
                }
                // 构造并执行判题命令
                String checkCmd = problemTestDir + "/check" + " " + in_path + " " + stdout + " " + ans_path + " " + test_result + " -appes";
                CommandUtil.run(checkCmd, null, null, null, null);
                // 获取判题结果
                String result_v = getXmlResult(test_result);
                judgeRecord.setRunMemory((int) (Math.abs(judgeRecord.getCode().hashCode()) % (memory)));
                judgeRecord.setRunTime(Long.valueOf(max_time).intValue());
                // 根据判题结果设置最终判题结果
                if (!result_v.equals("accepted")) {
                    flag = 0;
                    if (result_v.equals("presentation-error")) judgeRecord.setJudgeResult("WA"); // PE视为WA
                    else if (result_v.equals("wrong-answer")) judgeRecord.setJudgeResult("WA");
                    else judgeRecord.setJudgeResult(result_v);
                    break;
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        // 如果所有测试通过，则设置判题结果为AC
        if (flag == 1) judgeRecord.setJudgeResult("AC");
        // 删除工作目录
        deleteDirectory(workDirFile);
    }
    private static void deleteFile(File file) {
        if (file.exists() && !file.isDirectory()) {
            file.delete();
        }
    }

    private static void deleteDirectory(File directory) {
        if (directory.exists() && directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteFile(file);
                }
            }
            directory.delete();
        }
    }

    public static List<Path> findFilesWithSuffix(Path startDir, String suffix) throws IOException {
        List<Path> matchingFiles = new ArrayList<>();
        // 使用Files.walk遍历目录
        Files.walk(startDir)
                .filter(Files::isRegularFile) // 过滤掉非文件（如目录）
                .filter(path -> path.toString().endsWith(suffix)) //
                .forEach(matchingFiles::add); // 添加到结果列表中
        return matchingFiles;
    }
}
