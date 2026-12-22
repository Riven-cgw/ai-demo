package com.example.aidemo;



import com.alibaba.fastjson2.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class jsonObjectTest {
    public static void main(String[] args) {
        List<String> result = new ArrayList<>();
        Object data = JSONArray.of(result);  // data 实际是 JSONArray

// 使用时必须转型
        if (data instanceof JSONArray) {
            JSONArray array = (JSONArray) data;
            // 正常使用
        }
    }
}
