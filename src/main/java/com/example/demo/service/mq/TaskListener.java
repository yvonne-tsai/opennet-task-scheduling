package com.example.demo.service.mq;


import com.example.demo.constant.CommonConstant;
import com.example.demo.dto.TaskPayloadDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@RocketMQMessageListener(
        consumerGroup = "${rocketmq.producer.group}",
        topic = CommonConstant.MQ_TASK_TOPIC
)
public class TaskListener implements RocketMQListener<TaskPayloadDTO> {

    @Override
    public void onMessage(TaskPayloadDTO payloadDTO) {
        log.info("--- Received message ---");
        log.info("Type:    {}", payloadDTO.getType());
        log.info("Target:  {}", payloadDTO.getTarget());
        log.info("Message: {}", payloadDTO.getMessage());
    }
}
