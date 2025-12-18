#!/bin/bash

# 测试新接口脚本

echo "========================================="
echo "测试链条匹配接口"
echo "========================================="
echo ""

# 测试接口地址
API_URL="http://localhost:8080/api/chain-match/auto-match"

# 测试数据
TEST_DATA='{
  "initialCompany": "测试公司A",
  "transitionCompany1": "过渡公司1",
  "transitionCompany2": "过渡公司2",
  "endCompany": "结尾公司",
  "profitThreshold": 0.2
}'

echo "1. 测试接口连接..."
echo "请求地址: $API_URL"
echo ""

echo "2. 发送测试请求..."
echo "请求数据:"
echo "$TEST_DATA"
echo ""

# 发送请求
response=$(curl -s -X POST "$API_URL" \
  -H "Content-Type: application/json" \
  -d "$TEST_DATA")

echo "3. 响应结果:"
echo "$response" | python3 -m json.tool 2>/dev/null || echo "$response"
echo ""

echo "========================================="
echo "测试完成"
echo "========================================="
