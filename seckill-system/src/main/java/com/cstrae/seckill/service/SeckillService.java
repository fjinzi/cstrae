package com.cstrae.seckill.service;

import com.cstrae.seckill.dto.SeckillExecuteRequest;
import com.cstrae.seckill.dto.SeckillResult;

public interface SeckillService {
    
    SeckillResult executeSeckill(SeckillExecuteRequest request);
    
    void warmUpCache();
}
