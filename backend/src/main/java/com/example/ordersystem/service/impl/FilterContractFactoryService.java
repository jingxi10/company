package com.example.ordersystem.service.impl;

import com.example.ordersystem.common.ServerContractTemplateFiller;
import com.example.ordersystem.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Slf4j
@Service("FilterContractFactory")
public class FilterContractFactoryService {


    public void filterContract(ServerContractTemplateFiller sctf){

        try {
            String fileName = String.format("%s-%s",sctf.getPARTYANAME(),sctf.getPARTYBNAME());
            sctf.setFINISHED_FILE_PATH(sctf.getFINISHED_FILE_PATH()+fileName+System.currentTimeMillis()+".xlsx");
            sctf.fillTemplateToFinished();
        }catch (IOException ioe){
            log.error("合同填入失败");
            throw new BusinessException("合同填入失败，请检查合同信息，若仍失败，请联系管理员");
        }

    }



}
