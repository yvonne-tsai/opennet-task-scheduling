package com.example.demo.enums;

public enum TaskStatusEnum {
    PENDING,    // 任務已建立，尚未到期或尚未觸發
    TRIGGERED,  // 已到期且已發送到 MQ
    CANCELLED,  // 使用者主動取消
    DONE,       // MQ收到並成功處理
    FAILED      // 嘗試觸發失敗或是MQ收到處理失敗
}