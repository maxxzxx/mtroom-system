# 校园会议室预约系统接口设计（Spring Boot）

## 1. 设计约定
- 协议：HTTPS
- 风格：RESTful + JSON
- 基础路径：`/api/v1`
- 字符集：`UTF-8`
- 时间格式：`yyyy-MM-dd HH:mm:ss`（日期字段可用 `yyyy-MM-dd`，时间字段可用 `HH:mm:ss`）
- 鉴权方式：`JWT Bearer Token`
- 权限模型：RBAC（`USER` / `APPROVER` / `ADMIN`）

## 2. 通用响应模型
```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "traceId": "a1b2c3d4"
}
```

- `code=0` 表示成功，其它为业务错误
- 分页响应建议：
```json
{
  "list": [],
  "pageNum": 1,
  "pageSize": 10,
  "total": 100
}
```

## 3. 认证与授权接口

### 3.1 用户注册
- `POST /api/v1/auth/register`
- 权限：匿名
- 请求体：
```json
{
  "username": "zhangsan",
  "password": "P@ssw0rd",
  "realName": "张三",
  "phone": "13800000000",
  "email": "zhangsan@school.edu.cn",
  "userType": "TEACHER"
}
```
- 返回：用户ID

### 3.2 用户登录
- `POST /api/v1/auth/login`
- 权限：匿名
- 请求体：
```json
{
  "username": "zhangsan",
  "password": "P@ssw0rd"
}
```
- 返回：
```json
{
  "accessToken": "jwt-token",
  "tokenType": "Bearer",
  "expiresIn": 7200,
  "userInfo": {
    "id": 1,
    "username": "zhangsan",
    "realName": "张三",
    "roles": ["USER"]
  }
}
```

### 3.3 获取当前用户信息
- `GET /api/v1/auth/me`
- 权限：登录用户

### 3.4 修改密码
- `PUT /api/v1/auth/password`
- 权限：登录用户
- 请求体：
```json
{
  "oldPassword": "oldPwd",
  "newPassword": "newPwd"
}
```

### 3.5 退出登录
- `POST /api/v1/auth/logout`
- 权限：登录用户

## 4. 用户与角色管理接口

### 4.1 用户列表（分页）
- `GET /api/v1/users?pageNum=1&pageSize=10&username=&status=`
- 权限：`ADMIN`

### 4.2 用户详情
- `GET /api/v1/users/{id}`
- 权限：`ADMIN`

### 4.3 新增用户（后台）
- `POST /api/v1/users`
- 权限：`ADMIN`

### 4.4 修改用户
- `PUT /api/v1/users/{id}`
- 权限：`ADMIN`

### 4.5 启用/禁用用户
- `PATCH /api/v1/users/{id}/status`
- 权限：`ADMIN`
- 请求体：
```json
{
  "status": "ACTIVE"
}
```

### 4.6 分配角色
- `PUT /api/v1/users/{id}/roles`
- 权限：`ADMIN`
- 请求体：
```json
{
  "roleCodes": ["USER", "APPROVER"]
}
```

### 4.7 角色列表
- `GET /api/v1/roles`
- 权限：`ADMIN`

## 5. 会议室管理接口

### 5.1 会议室列表（分页 + 条件）
- `GET /api/v1/rooms?pageNum=1&pageSize=10&keyword=&minCapacity=&status=&building=&equipmentCodes=`
- 权限：登录用户
- 说明：`equipmentCodes` 逗号分隔，如 `PROJECTOR,WHITEBOARD`

### 5.2 会议室详情
- `GET /api/v1/rooms/{id}`
- 权限：登录用户

### 5.3 新增会议室
- `POST /api/v1/rooms`
- 权限：`ADMIN`
- 请求体：
```json
{
  "roomCode": "A-101",
  "roomName": "行政楼第一会议室",
  "building": "行政楼",
  "roomNo": "101",
  "capacity": 30,
  "status": "AVAILABLE",
  "remark": "含视频会议设备",
  "equipments": [
    {"equipCode": "PROJECTOR", "quantity": 1},
    {"equipCode": "WHITEBOARD", "quantity": 1}
  ]
}
```

### 5.4 修改会议室
- `PUT /api/v1/rooms/{id}`
- 权限：`ADMIN`

### 5.5 删除会议室
- `DELETE /api/v1/rooms/{id}`
- 权限：`ADMIN`
- 说明：存在未来有效预约时应拒绝删除

### 5.6 更新会议室状态
- `PATCH /api/v1/rooms/{id}/status`
- 权限：`ADMIN`
- 请求体：
```json
{
  "status": "MAINTENANCE"
}
```

### 5.7 设备字典列表
- `GET /api/v1/equipments`
- 权限：登录用户

## 6. 会议室可用性与查询接口

### 6.1 某日会议室占用时间表
- `GET /api/v1/rooms/{id}/schedule?date=2026-03-10`
- 权限：登录用户
- 返回：当天预约区间列表（含状态）

### 6.2 可用会议室查询（按时间段）
- `GET /api/v1/rooms/available?date=2026-03-10&startTime=14:00:00&endTime=16:00:00&minCapacity=20&equipmentCodes=PROJECTOR`
- 权限：登录用户

## 7. 预约管理接口

### 7.1 创建预约申请
- `POST /api/v1/reservations`
- 权限：`USER`/`APPROVER`/`ADMIN`
- 请求体：
```json
{
  "topic": "毕业设计开题会",
  "contactPhone": "13800000000",
  "roomId": 1,
  "bookingDate": "2026-03-12",
  "startTime": "15:00:00",
  "endTime": "17:00:00",
  "attendeeCount": 25,
  "description": "开题答辩准备会议"
}
```
- 说明：数据库触发器会做会议室状态与冲突校验

### 7.2 我的预约列表
- `GET /api/v1/reservations/mine?pageNum=1&pageSize=10&status=&fromDate=&toDate=`
- 权限：登录用户

### 7.3 预约详情
- `GET /api/v1/reservations/{id}`
- 权限：本人、`APPROVER`、`ADMIN`

### 7.4 取消预约
- `PATCH /api/v1/reservations/{id}/cancel`
- 权限：本人、`ADMIN`
- 请求体：
```json
{
  "reason": "会议延期"
}
```
- 说明：仅会议开始前允许取消

### 7.5 管理员预约列表
- `GET /api/v1/reservations?pageNum=1&pageSize=10&status=&roomId=&applicantId=&fromDate=&toDate=`
- 权限：`APPROVER`、`ADMIN`

### 7.6 修改预约（异常修正）
- `PUT /api/v1/reservations/{id}`
- 权限：`ADMIN`

### 7.7 删除异常预约
- `DELETE /api/v1/reservations/{id}`
- 权限：`ADMIN`

## 8. 审批接口

### 8.1 待审批列表
- `GET /api/v1/approvals/pending?pageNum=1&pageSize=10&roomId=&date=`
- 权限：`APPROVER`、`ADMIN`

### 8.2 审批通过/拒绝
- `POST /api/v1/approvals`
- 权限：`APPROVER`、`ADMIN`
- 请求体：
```json
{
  "reservationId": 1001,
  "decision": "APPROVED",
  "comment": "同意使用"
}
```
- 说明：写入 `reservation_approval` 后触发器自动回写预约状态

### 8.3 审批历史
- `GET /api/v1/approvals?pageNum=1&pageSize=10&reservationId=&approverId=&decision=`
- 权限：`APPROVER`、`ADMIN`

## 9. 通知接口

### 9.1 我的通知列表
- `GET /api/v1/notifications?pageNum=1&pageSize=10&isRead=&noticeType=`
- 权限：登录用户

### 9.2 通知详情
- `GET /api/v1/notifications/{id}`
- 权限：通知接收人

### 9.3 标记已读
- `PATCH /api/v1/notifications/{id}/read`
- 权限：通知接收人

### 9.4 全部标记已读
- `PATCH /api/v1/notifications/read-all`
- 权限：登录用户

## 10. 统计与报表接口

### 10.1 会议室使用统计
- `GET /api/v1/stats/rooms/usage?fromDate=2026-03-01&toDate=2026-03-31`
- 权限：`ADMIN`
- 数据来源：`v_room_usage_stats`

### 10.2 每日预约统计
- `GET /api/v1/stats/reservations/daily?fromDate=2026-03-01&toDate=2026-03-31`
- 权限：`ADMIN`
- 数据来源：`v_booking_daily_stats`

### 10.3 每月预约统计
- `GET /api/v1/stats/reservations/monthly?year=2026`
- 权限：`ADMIN`
- 数据来源：`v_booking_monthly_stats`

### 10.4 审批通过率统计
- `GET /api/v1/stats/approvals/rate?year=2026`
- 权限：`ADMIN`
- 数据来源：`v_approval_rate`

### 10.5 会议室预约频率
- `GET /api/v1/stats/rooms/frequency?fromDate=2026-03-01&toDate=2026-03-31`
- 权限：`ADMIN`
- 数据来源：`v_room_booking_frequency`

### 10.6 导出报表（Excel）
- `GET /api/v1/reports/export?type=ROOM_USAGE&fromDate=2026-03-01&toDate=2026-03-31`
- 权限：`ADMIN`
- 返回：文件流（`application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`）

## 11. 日志接口

### 11.1 登录日志查询
- `GET /api/v1/logs/login?pageNum=1&pageSize=10&username=&result=&fromTime=&toTime=`
- 权限：`ADMIN`

### 11.2 操作日志查询
- `GET /api/v1/logs/operations?pageNum=1&pageSize=10&module=&action=&userId=&fromTime=&toTime=`
- 权限：`ADMIN`

## 12. 错误码建议
- `0`：成功
- `40001`：参数校验失败
- `40002`：时间范围非法（`startTime >= endTime`）
- `40101`：未登录或Token失效
- `40301`：无权限访问
- `40401`：资源不存在
- `40901`：预约时间冲突
- `40902`：会议室不可预约
- `40903`：会议开始后不可取消
- `50000`：系统内部错误

## 13. DTO 建议（Spring Boot）
- 认证：`RegisterRequest`、`LoginRequest`、`LoginResponse`
- 会议室：`RoomCreateRequest`、`RoomUpdateRequest`、`RoomVO`
- 预约：`ReservationCreateRequest`、`ReservationCancelRequest`、`ReservationVO`
- 审批：`ApprovalRequest`、`ApprovalVO`
- 通知：`NotificationVO`
- 统计：`RoomUsageStatVO`、`DailyBookingStatVO`、`ApprovalRateVO`

## 14. 控制器分层建议
- `AuthController`
- `UserController`
- `RoleController`
- `RoomController`
- `ReservationController`
- `ApprovalController`
- `NotificationController`
- `StatsController`
- `ReportController`
- `LogController`

## 15. 与数据库约束的对齐点
- 预约冲突：应用层先查一次 + 数据库触发器兜底
- 审批结果：通过写 `reservation_approval` 驱动状态变更
- 取消规则：应用层判断 + 触发器二次校验
- 统计查询优先走视图，减少重复 SQL
