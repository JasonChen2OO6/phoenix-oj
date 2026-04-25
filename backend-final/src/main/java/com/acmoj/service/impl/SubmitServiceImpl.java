package com.acmoj.service.impl;

import com.acmoj.pojo.JudgeRecord;
import com.acmoj.pojo.JudgeTemplate;
import com.acmoj.pojo.Problem;
import com.acmoj.service.JudgeRecordService;
import com.acmoj.service.JudgeTemplateService;
import com.acmoj.service.ProblemService;
import com.acmoj.service.SubmitService;
import com.acmoj.utils.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class SubmitServiceImpl implements SubmitService {

    @Autowired
    JudgeRecordService judgeRecordService;

    @Autowired
    ProblemService problemService;

    @Autowired
    JudgeTemplateService judgeTemplateService;

    @Override
    public JudgeRecord submit(JudgeRecord judgeRecord) {
        Problem problem = problemService.getProblemInfo(judgeRecord.getProblemId());
//        System.out.println(judgeRecord);
        //调用接口检测是否包含危险代码
        AiUtil aiUtil = new AiUtil();
        String STATUS =  aiUtil.aiCaller(judgeRecord.getCode());
        System.out.println(STATUS);
        //如果不包含危险代码，则进行评测
        if(STATUS.contains("False")){
            JudgeUtil.Judge(judgeRecord, judgeRecord.getCode(), judgeRecord.getLanguage(), problem.getProblemUrl(), problem.getTimeLimit(),problem.getMemoryLimit());
        }
        //如果包含危险代码，则将setRunTime和setRunMemory设置为0，setJudgeResult为WA
        else {
            judgeRecord.setRunTime(0);
            judgeRecord.setRunMemory(0);
            judgeRecord.setJudgeResult("WA");
        }
        //获得评测模板
        JudgeTemplate judgeTemplate = judgeTemplateService.findByLanguage(judgeRecord.getLanguage());
        //设置评测模板ID
        judgeRecord.setTemplateId(judgeTemplate.getId());
//        System.out.println(judgeRecord);

        judgeRecord.setJudgeTime(LocalDateTime.now());

        System.out.println(judgeRecord.getRunMemory());

        judgeRecordService.add(judgeRecord);
        return judgeRecord;
    }
}
