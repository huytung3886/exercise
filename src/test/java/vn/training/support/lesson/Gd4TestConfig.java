package vn.training.support.lesson;

import org.springframework.boot.test.context.TestConfiguration;

// Chỗ trống cho giai đoạn 4: container (Redis, MinIO, Kafka...) và bean chỉ dùng khi test.
// File này bị bai-hoc của giai đoạn 4 ghi đè, không sửa ở đây.
@TestConfiguration(proxyBeanMethods = false)
public class Gd4TestConfig {}
