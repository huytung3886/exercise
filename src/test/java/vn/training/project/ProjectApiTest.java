package vn.training.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import vn.training.common.enums.Role;
import vn.training.support.IntegrationTest;
import vn.training.user.entity.User;

class ProjectApiTest extends IntegrationTest {

    private Cookie manager;
    private User an;
    private User binh;

    @BeforeEach
    void setUp() throws Exception {
        manager = loginAs("quanly", Role.MANAGER);
        an = createUser("an", Role.MEMBER);
        binh = createUser("binh", Role.MEMBER);
    }

    @Test
    @DisplayName("tạo project: 201, ETag \"0\", mã viết hoa, trả kèm thành viên")
    void create_success() throws Exception {
        createProject("crm", an.getId(), "OWNER", binh.getId(), "MEMBER")
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.code").value("CRM"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.members[*].username", containsInAnyOrder("an", "binh")));
    }

    @Test
    @DisplayName("tạo project thiếu tên, không có thành viên: 400 mã 0402 kèm danh sách trường lỗi")
    void create_validation() throws Exception {
        mockMvc.perform(
                        post("/api/v1/projects")
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"code": "CRM", "name": " ", "status": "ACTIVE",
                                         "startDate": "2026-01-01", "members": []}
                                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("0402"))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "members")));
    }

    @Test
    @DisplayName("gửi trường lạ: 400 mã 0400; enum sai: 400 mã 0403")
    void create_badJson() throws Exception {
        mockMvc.perform(
                        post("/api/v1/projects")
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"code\": \"CRM\", \"owner\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("0400"))
                .andExpect(jsonPath("$.errors[0].field").value("owner"));

        mockMvc.perform(
                        post("/api/v1/projects")
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"code\": \"CRM\", \"status\": \"XYZ\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("0403"))
                .andExpect(jsonPath("$.errors[0].field").value("status"));
    }

    @Test
    @DisplayName(
            "quy tắc nghiệp vụ: không có OWNER, user không tồn tại, ngày kết thúc trước ngày bắt đầu đều trả 422")
    void create_businessRules() throws Exception {
        createProject("crm", an.getId(), "MEMBER")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.key").value("project.ownerRequired"));

        createProject("crm", an.getId(), "OWNER", 999999L, "MEMBER")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].field").value("members[1].userId"));

        createProject("crm", an.getId(), "OWNER", an.getId(), "MEMBER")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.key").value("project.memberDuplicated"));

        mockMvc.perform(
                        post("/api/v1/projects")
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        projectJsonWithDates(
                                                "crm",
                                                "2026-05-01",
                                                "2026-04-01",
                                                an.getId(),
                                                "OWNER")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].field").value("endDate"));
    }

    @Test
    @DisplayName("tạo trùng mã (không phân biệt hoa thường): 409 mã 0490")
    void create_duplicateCode() throws Exception {
        createProject("CRM", an.getId(), "OWNER").andExpect(status().isCreated());

        createProject("crm", an.getId(), "OWNER")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("0490"))
                .andExpect(jsonPath("$.errors[0].field").value("code"));
    }

    @Test
    @DisplayName(
            "xem chi tiết: 200 kèm ETag; gửi If-None-Match đúng version: 304; id không có: 404 mã 0441")
    void getById() throws Exception {
        long id = createdId(createProject("crm", an.getId(), "OWNER"));

        mockMvc.perform(get("/api/v1/projects/" + id).cookie(manager))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.members[0].fullName").value("Nguyễn Văn an"));

        mockMvc.perform(
                        get("/api/v1/projects/" + id)
                                .cookie(manager)
                                .header(HttpHeaders.IF_NONE_MATCH, "\"0\""))
                .andExpect(status().isNotModified());

        mockMvc.perform(get("/api/v1/projects/999999").cookie(manager))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("0441"));
    }

    @Test
    @DisplayName("sửa: bỏ 1 thành viên, thêm 1 thành viên, version tăng lên 1")
    void update_syncMembers() throws Exception {
        User cuong = createUser("cuong", Role.MEMBER);
        long id = createdId(createProject("crm", an.getId(), "OWNER", binh.getId(), "MEMBER"));

        mockMvc.perform(
                        put("/api/v1/projects/" + id)
                                .cookie(manager)
                                .header(HttpHeaders.IF_MATCH, "\"0\"")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        projectJson(
                                                "crm",
                                                an.getId(),
                                                "OWNER",
                                                cuong.getId(),
                                                "MEMBER")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.members[*].username", containsInAnyOrder("an", "cuong")));
    }

    @Test
    @DisplayName("sửa chỉ đổi vai trò thành viên (bảng con) thì version vẫn tăng")
    void update_onlyChildChanged() throws Exception {
        long id = createdId(createProject("crm", an.getId(), "OWNER", binh.getId(), "MEMBER"));

        mockMvc.perform(
                        put("/api/v1/projects/" + id)
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        projectJson(
                                                "crm",
                                                an.getId(),
                                                "OWNER",
                                                binh.getId(),
                                                "OWNER",
                                                0L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.members[?(@.username == 'binh')].role").value("OWNER"));
    }

    @Test
    @DisplayName(
            "sửa sai version: không gửi 428 mã 0428, If-Match cũ 412, version trong body cũ 409, đổi mã 422")
    void update_versionRules() throws Exception {
        long id = createdId(createProject("crm", an.getId(), "OWNER"));
        String body = projectJson("crm", an.getId(), "OWNER");

        mockMvc.perform(
                        put("/api/v1/projects/" + id)
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isPreconditionRequired())
                .andExpect(jsonPath("$.code").value("0428"))
                .andExpect(jsonPath("$.key").value("version.required"));

        mockMvc.perform(
                        put("/api/v1/projects/" + id)
                                .cookie(manager)
                                .header(HttpHeaders.IF_MATCH, "\"5\"")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.code").value("0491"))
                .andExpect(jsonPath("$.currentVersion").value(0));

        mockMvc.perform(
                        put("/api/v1/projects/" + id)
                                .cookie(manager)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(projectJson("crm", an.getId(), "OWNER", 5L)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("0491"));

        mockMvc.perform(
                        put("/api/v1/projects/" + id)
                                .cookie(manager)
                                .header(HttpHeaders.IF_MATCH, "\"0\"")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(projectJson("erp", an.getId(), "OWNER")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.key").value("field.immutable"));
    }

    @Test
    @DisplayName("xoá mềm: thiếu If-Match 428; xoá 204; xem lại 404; thùng rác có; khôi phục 200")
    void delete_andRestore() throws Exception {
        long id = createdId(createProject("crm", an.getId(), "OWNER"));

        mockMvc.perform(delete("/api/v1/projects/" + id).cookie(manager))
                .andExpect(status().isPreconditionRequired());
        mockMvc.perform(
                        delete("/api/v1/projects/" + id)
                                .cookie(manager)
                                .header(HttpHeaders.IF_MATCH, "\"0\""))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/projects/" + id).cookie(manager))
                .andExpect(status().isNotFound());

        search("{\"includeDeleted\": \"only\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metaData.totalCount").value(1))
                .andExpect(jsonPath("$.data[0].id").value(id));

        mockMvc.perform(post("/api/v1/projects/" + id + "/restore").cookie(manager))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("CRM"));
    }

    @Test
    @DisplayName(
            "xoá rồi tạo lại mã cũ được; khôi phục bản cũ khi mã đã có người dùng: 409 mã 0490")
    void restore_conflict() throws Exception {
        long oldId = createdId(createProject("crm", an.getId(), "OWNER"));
        mockMvc.perform(
                        delete("/api/v1/projects/" + oldId)
                                .cookie(manager)
                                .header(HttpHeaders.IF_MATCH, "\"0\""))
                .andExpect(status().isNoContent());

        createProject("crm", binh.getId(), "OWNER").andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/projects/" + oldId + "/restore").cookie(manager))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("0490"));
    }

    @Test
    @DisplayName(
            "tìm kiếm: lọc keyword, status, thành viên; sắp xếp; phân trang; trường sort lạ 400 mã 0404")
    void search_filters() throws Exception {
        createProject("crm", an.getId(), "OWNER").andExpect(status().isCreated());
        createProject("erp", binh.getId(), "OWNER").andExpect(status().isCreated());
        createProject("hrm", an.getId(), "OWNER", binh.getId(), "MEMBER")
                .andExpect(status().isCreated());

        search("{\"filters\": {\"memberUserId\": " + binh.getId() + "}, \"sort\": [\"code,desc\"]}")
                .andExpect(jsonPath("$.metaData.totalCount").value(2))
                .andExpect(jsonPath("$.data[0].code").value("HRM"))
                .andExpect(jsonPath("$.data[1].code").value("ERP"));

        search(
                        "{\"filters\": {\"keyword\": \"rm\", \"status\": \"ACTIVE\"}, \"page\": 2, \"pageSize\": 1}")
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].code").value("HRM"))
                .andExpect(jsonPath("$.metaData.page").value(2))
                .andExpect(jsonPath("$.metaData.pageCount").value(2))
                .andExpect(jsonPath("$.metaData.hasNext").value(false));

        search("{\"filters\": {\"keyword\": \"%\"}}")
                .andExpect(jsonPath("$.metaData.totalCount").value(0));

        search("{\"sort\": [\"password\"]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("0404"));
    }

    @Test
    @DisplayName("MEMBER được tìm kiếm nhưng không được tạo, không được xem thùng rác: 403 mã 0411")
    void member_permissions() throws Exception {
        Cookie member = accessCookie(login("an"));

        mockMvc.perform(
                        post("/api/v1/projects/search")
                                .cookie(member)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(
                        post("/api/v1/projects")
                                .cookie(member)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(projectJson("crm", an.getId(), "OWNER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("0411"));

        mockMvc.perform(
                        post("/api/v1/projects/search")
                                .cookie(member)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"includeDeleted\": \"only\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Accept-Language: en thì câu lỗi tiếng Anh, mặc định tiếng Việt")
    void errorMessage_i18n() throws Exception {
        mockMvc.perform(
                        get("/api/v1/projects/999999")
                                .cookie(manager)
                                .header(HttpHeaders.ACCEPT_LANGUAGE, "en"))
                .andExpect(jsonPath("$.message").value("project with id 999999 not found"));

        mockMvc.perform(get("/api/v1/projects/999999").cookie(manager))
                .andExpect(jsonPath("$.message").value("Không tìm thấy project có id 999999"));
    }

    // springdoc không đọc được status lúc chạy (ResponseUtils.created), thiếu @ApiResponse
    // thì tài liệu ghi 200
    @Test
    @DisplayName("/v3/api-docs ghi đúng mã thành công: tạo 201 kèm schema, xoá 204")
    void apiDocs_successCodes() throws Exception {
        JsonNode paths = json(mockMvc.perform(get("/v3/api-docs")).andReturn()).get("paths");
        JsonNode create = paths.at("/~1api~1v1~1projects/post/responses");
        JsonNode delete = paths.at("/~1api~1v1~1projects~1{id}/delete/responses");

        assertThat(create.fieldNames()).toIterable().containsExactly("201");
        assertThat(create.at("/201/content/*~1*/schema/$ref").asText())
                .endsWith("/ProjectResponse");
        assertThat(delete.fieldNames()).toIterable().containsExactly("204");
        assertThat(paths.at("/~1api~1v1~1users/post/responses").has("201")).isTrue();
        assertThat(paths.at("/~1auth~1logout/post/responses").has("204")).isTrue();
    }

    private ResultActions createProject(String code, Object... members) throws Exception {
        return mockMvc.perform(
                post("/api/v1/projects")
                        .cookie(manager)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(code, members)));
    }

    private ResultActions search(String body) throws Exception {
        return mockMvc.perform(
                post("/api/v1/projects/search")
                        .cookie(manager)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private long createdId(ResultActions result) throws Exception {
        return json(result.andExpect(status().isCreated()).andReturn()).get("id").asLong();
    }

    // members: userId, role, userId, role, ...; số Long lẻ ở cuối là version
    private static String projectJson(String code, Object... args) {
        return projectJsonWithDates(code, "2026-01-01", null, args);
    }

    private static String projectJsonWithDates(
            String code, String startDate, String endDate, Object... args) {
        StringBuilder members = new StringBuilder();
        Long version = null;
        int count = args.length;
        if (count % 2 == 1) {
            version = (Long) args[count - 1];
            count--;
        }
        for (int i = 0; i < count; i += 2) {
            if (!members.isEmpty()) {
                members.append(", ");
            }
            members.append("{\"userId\": ")
                    .append(args[i])
                    .append(", \"role\": \"")
                    .append(args[i + 1])
                    .append("\"}");
        }
        return """
        {"code": "%s", "name": "Dự án %s", "status": "ACTIVE", "startDate": "%s", "endDate": %s,
         "members": [%s], "version": %s}
        """
                .formatted(
                        code,
                        code,
                        startDate,
                        endDate == null ? "null" : "\"" + endDate + "\"",
                        members,
                        version);
    }
}
