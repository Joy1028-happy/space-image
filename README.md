# Space Image

Space Image 是一个基于 Spring Boot 的图片管理后端，支持公共图库、个人空间和团队空间。

## 主要功能

- 图片上传、审核、编辑和搜索
- 团队成员管理、权限控制和实时协作编辑
- 空间用量统计

## 本地启动

1. 准备 JDK 17、Maven、MySQL 和 Redis。
2. 在 MySQL 中执行 [`sql/create_table.sql`](sql/create_table.sql)，创建 `yu_picture` 数据库和相关表。
3. 参考 [`application.yml`](src/main/resources/application.yml)，在 `src/main/resources/` 下创建 `application-local.yml`，填写 MySQL、Redis 和腾讯云 COS 配置。密钥和密码也可以通过 `MYSQL_PASSWORD`、`COS_SECRET_ID`、`COS_SECRET_KEY` 环境变量提供，阿里云 API 密钥对应可选的 `ALIYUN_AI_API_KEY`。
4. 在项目根目录执行以下命令。

   ```bash
   mvn spring-boot:run "-Dspring-boot.run.profiles=local"
   ```

## 本地访问

- [Knife4j 接口文档](http://localhost:8123/api/doc.html)
- [健康检查](http://localhost:8123/api/health)
