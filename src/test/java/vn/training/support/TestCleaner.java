package vn.training.support;

/**
 * Dọn dữ liệu ngoài DB sau mỗi test (xoá key Redis, file trên MinIO...). Khai thành bean trong
 * GdNTestConfig, IntegrationTest gọi sau khi đã xoá dữ liệu các bảng.
 */
public interface TestCleaner {

    void clean();
}
