package org.example.gray.graydemo.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.gray.graydemo.common.Result;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

public class ResponseUtil {

    private static final ObjectMapper mapper = new ObjectMapper();

    /** 输出统一 JSON 格式响应 */
    public static void writeJson(HttpServletResponse resp, Result<?> result) throws IOException {
        resp.setStatus(result.getCode());
        resp.setContentType("application/json;charset=UTF-8");
        mapper.writeValue(resp.getWriter(), result);
    }
}
