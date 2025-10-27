## 1) Assignment Overview

This project implements a **Task Scheduling Service** that allows clients to schedule tasks for future execution via REST API.

Scheduled tasks are:
- persisted in **MySQL**
- inserted into **Redis ZSET** as a delay queue
- periodically polled by a background scheduler
- published to **RocketMQ** when due
- and support cancel / query / listing operations via REST API

Technologies used:
- Java 21+, Spring Boot
- MySQL for persistence
- Redis for delay queue & caching
- RocketMQ for downstream messaging

---

## 2) Environment Setup & Run Guide

### 2.1 Required Docker Images (ARM Mac compatible)

| Component | Image |
|----------|-------|
| RocketMQ NameSrv & Broker | `apache/rocketmq:5.3.3` |
| RocketMQ Dashboard | `apacherocketmq/rocketmq-dashboard:latest` |

---

### 2.2 RocketMQ broker.conf Configuration

Make sure the following is set in `broker.conf`:

```properties
brokerIP1=localhost

# For development convenience, auto-creation of topics is enabled.
# In production, it is recommended to disable this and create topics using mqadmin instead.
autoCreateTopicEnable=true
```

### 2.3 Run the Spring Boot Application

```properties
# Using Maven wrapper
./mvnw spring-boot:run

# Using IDE
launched via IDE (IntelliJ Run)
```

---

## 3) API Usage Examples (with curl)
### Base URL
```
http://localhost:8081
```

### 1️⃣ Create Scheduled Task

```bash
curl -X POST http://localhost:8081/tasks \
  -H "Content-Type:' application/json" \
  -d '{
    "taskId": "abc-123",
    "executeAt": "2025-07-21T15:00:00Z",
    "payload": {
      "type": "email",
      "target": "hello@example.com",
      "message": "This is a scheduled task!"
    }
  }'
```

**Response:**

| Status Code | Error Code             | Error Message              | Description               |
|-------------|------------------------|----------------------------|---------------------------|
| **200**     | —                      | —                          | Task created successfully |
| **400**     | `DUPLICATED_TASK_ID`   | Duplicated task ID         | Task ID already exists in the system |
| **400**     | `INVALID_EXECUTED_TIME`| Invalid executed time      | `executeAt` is invalid    |


### 2️⃣ Get Task by ID

```bash
curl -X GET http://localhost:8081/tasks/abc-1234
```

**Response:**
```json
{
  "data": {
    "taskId": "abc-1234",
    "status": "TRIGGERED",
    "payload": {
      "type": "email",
      "target": "hello@example.com",
      "message": "This is a scheduled task!"
    },
    "executeAt": "2025-10-27T01:13:00Z"
  }
}
```
**Response for incorrect task ID:**
```json
{
  "data": null,
  "code": "TASK_NOT_FOUND",
  "message": "Task not found"
}
```

| Status Code | Error Code              | Error Message         | Description                       |
|-------------|-------------------------|-----------------------|-----------------------------------|
| **200**     | —                       | —                     | Task query successfully           |
| **404**     | `TASK_NOT_FOUND`        | Task not found        | Can not find the task by ID       |


### 3️⃣ List Pending Tasks

```bash
# Get all pending tasks (default page=0, size=10)
curl -X GET "http://localhost:8081/tasks?status=PENDING"
```

**Response:**

```json
[
  {
    "taskId": "abc-1234",
    "status": "PENDING",
    "payload": {
      "type": "email",
      "target": "hello@example.com",
      "message": "This is a scheduled task!"
    },
    "executeAt": "2025-10-26T20:59:00Z"
  },
   ...
]
```

### 4️⃣ Cancel Scheduled Task

```bash
curl -X DELETE http://localhost:8081/tasks/abc-1234
```

**Response**

- status code: 200 ok
