from pathlib import Path

src = Path(r"d:\sport\sportbet-test\jmeter\baccarat-exercise5.jmx")
text = src.read_text(encoding="utf-8")

text = text.replace(
    '<stringProp name="JSONPostProcessor.referenceNames">accessToken</stringProp>\n            <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.accessToken</stringProp>',
    '<stringProp name="JSONPostProcessor.referenceNames">accessToken;userId</stringProp>\n            <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.accessToken;$.data.userInfo.userId</stringProp>',
    1,
)

text = text.replace(
    'testname="测试计划"',
    'testname="SportBet 练习6-幂等键专项"',
    1,
)

bet_block = '''          <JSR223PreProcessor guiclass="TestBeanGUI" testclass="JSR223PreProcessor" testname="6-生成功率等键" enabled="true">
            <stringProp name="scriptLanguage">groovy</stringProp>
            <stringProp name="parameters"></stringProp>
            <stringProp name="filename"></stringProp>
            <stringProp name="cacheKey">true</stringProp>
            <stringProp name="script">if (!vars.get('idemKey')) {
    vars.put('idemKey', 'JM-IDEM-' + System.currentTimeMillis())
    vars.put('idemKey2', vars.get('idemKey') + '-NEW')
}
</stringProp>
          </JSR223PreProcessor>
          <hashTree/>
          <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="6.1下注-第1次" enabled="true">
            <boolProp name="HTTPSampler.postBodyRaw">true</boolProp>
            <elementProp name="HTTPsampler.Arguments" elementType="Arguments">
              <collectionProp name="Arguments.arguments">
                <elementProp name="" elementType="HTTPArgument">
                  <boolProp name="HTTPArgument.always_encode">false</boolProp>
                  <stringProp name="Argument.value">{&#xd;
  &quot;tableId&quot;: ${tableId},&#xd;
  &quot;betAreas&quot;: [&#xd;
    { &quot;area&quot;: &quot;BANKER&quot;, &quot;amount&quot;: 100 }&#xd;
  ],&#xd;
  &quot;idempotentKey&quot;: &quot;${idemKey}&quot;&#xd;
}</stringProp>
                  <stringProp name="Argument.metadata">=</stringProp>
                </elementProp>
              </collectionProp>
            </elementProp>
            <stringProp name="HTTPSampler.path">/api/baccarat/bet</stringProp>
            <stringProp name="HTTPSampler.method">POST</stringProp>
            <boolProp name="HTTPSampler.follow_redirects">true</boolProp>
            <boolProp name="HTTPSampler.use_keepalive">true</boolProp>
            <boolProp name="HTTPSampler.DO_MULTIPART_POST">false</boolProp>
          </HTTPSamplerProxy>
          <hashTree>
            <HeaderManager guiclass="HeaderPanel" testclass="HeaderManager" testname="bet1-auth头" enabled="true">
              <collectionProp name="HeaderManager.headers">
                <elementProp name="" elementType="Header">
                  <stringProp name="Header.name">Authorization</stringProp>
                  <stringProp name="Header.value">Bearer ${accessToken}</stringProp>
                </elementProp>
              </collectionProp>
            </HeaderManager>
            <hashTree/>
            <JSONPostProcessor guiclass="JSONPostProcessorGui" testclass="JSONPostProcessor" testname="bet1-orderNo提取" enabled="true">
              <stringProp name="JSONPostProcessor.referenceNames">orderNo1</stringProp>
              <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.orderNo</stringProp>
              <stringProp name="JSONPostProcessor.match_numbers">1</stringProp>
            </JSONPostProcessor>
            <hashTree/>
            <JSONPathAssertion guiclass="JSONPathAssertionGui" testclass="JSONPathAssertion" testname="bet1-code断言" enabled="true">
              <stringProp name="JSON_PATH">$.code</stringProp>
              <stringProp name="EXPECTED_VALUE">0</stringProp>
              <boolProp name="JSONVALIDATION">true</boolProp>
              <boolProp name="EXPECT_NULL">false</boolProp>
              <boolProp name="INVERT">false</boolProp>
              <boolProp name="ISREGEX">true</boolProp>
            </JSONPathAssertion>
            <hashTree/>
          </hashTree>
          <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="6.2下注-相同key" enabled="true">
            <boolProp name="HTTPSampler.postBodyRaw">true</boolProp>
            <elementProp name="HTTPsampler.Arguments" elementType="Arguments">
              <collectionProp name="Arguments.arguments">
                <elementProp name="" elementType="HTTPArgument">
                  <boolProp name="HTTPArgument.always_encode">false</boolProp>
                  <stringProp name="Argument.value">{&#xd;
  &quot;tableId&quot;: ${tableId},&#xd;
  &quot;betAreas&quot;: [&#xd;
    { &quot;area&quot;: &quot;BANKER&quot;, &quot;amount&quot;: 100 }&#xd;
  ],&#xd;
  &quot;idempotentKey&quot;: &quot;${idemKey}&quot;&#xd;
}</stringProp>
                  <stringProp name="Argument.metadata">=</stringProp>
                </elementProp>
              </collectionProp>
            </elementProp>
            <stringProp name="HTTPSampler.path">/api/baccarat/bet</stringProp>
            <stringProp name="HTTPSampler.method">POST</stringProp>
            <boolProp name="HTTPSampler.follow_redirects">true</boolProp>
            <boolProp name="HTTPSampler.use_keepalive">true</boolProp>
            <boolProp name="HTTPSampler.DO_MULTIPART_POST">false</boolProp>
          </HTTPSamplerProxy>
          <hashTree>
            <HeaderManager guiclass="HeaderPanel" testclass="HeaderManager" testname="bet2-auth头" enabled="true">
              <collectionProp name="HeaderManager.headers">
                <elementProp name="" elementType="Header">
                  <stringProp name="Header.name">Authorization</stringProp>
                  <stringProp name="Header.value">Bearer ${accessToken}</stringProp>
                </elementProp>
              </collectionProp>
            </HeaderManager>
            <hashTree/>
            <JSONPostProcessor guiclass="JSONPostProcessorGui" testclass="JSONPostProcessor" testname="bet2-orderNo提取" enabled="true">
              <stringProp name="JSONPostProcessor.referenceNames">orderNo2</stringProp>
              <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.orderNo</stringProp>
              <stringProp name="JSONPostProcessor.match_numbers">1</stringProp>
            </JSONPostProcessor>
            <hashTree/>
            <JSONPathAssertion guiclass="JSONPathAssertionGui" testclass="JSONPathAssertion" testname="bet2-code断言" enabled="true">
              <stringProp name="JSON_PATH">$.code</stringProp>
              <stringProp name="EXPECTED_VALUE">0</stringProp>
              <boolProp name="JSONVALIDATION">true</boolProp>
              <boolProp name="EXPECT_NULL">false</boolProp>
              <boolProp name="INVERT">false</boolProp>
              <boolProp name="ISREGEX">true</boolProp>
            </JSONPathAssertion>
            <hashTree/>
          </hashTree>
          <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="6.3下注-不同key" enabled="true">
            <boolProp name="HTTPSampler.postBodyRaw">true</boolProp>
            <elementProp name="HTTPsampler.Arguments" elementType="Arguments">
              <collectionProp name="Arguments.arguments">
                <elementProp name="" elementType="HTTPArgument">
                  <boolProp name="HTTPArgument.always_encode">false</boolProp>
                  <stringProp name="Argument.value">{&#xd;
  &quot;tableId&quot;: ${tableId},&#xd;
  &quot;betAreas&quot;: [&#xd;
    { &quot;area&quot;: &quot;BANKER&quot;, &quot;amount&quot;: 100 }&#xd;
  ],&#xd;
  &quot;idempotentKey&quot;: &quot;${idemKey2}&quot;&#xd;
}</stringProp>
                  <stringProp name="Argument.metadata">=</stringProp>
                </elementProp>
              </collectionProp>
            </elementProp>
            <stringProp name="HTTPSampler.path">/api/baccarat/bet</stringProp>
            <stringProp name="HTTPSampler.method">POST</stringProp>
            <boolProp name="HTTPSampler.follow_redirects">true</boolProp>
            <boolProp name="HTTPSampler.use_keepalive">true</boolProp>
            <boolProp name="HTTPSampler.DO_MULTIPART_POST">false</boolProp>
          </HTTPSamplerProxy>
          <hashTree>
            <HeaderManager guiclass="HeaderPanel" testclass="HeaderManager" testname="bet3-auth头" enabled="true">
              <collectionProp name="HeaderManager.headers">
                <elementProp name="" elementType="Header">
                  <stringProp name="Header.name">Authorization</stringProp>
                  <stringProp name="Header.value">Bearer ${accessToken}</stringProp>
                </elementProp>
              </collectionProp>
            </HeaderManager>
            <hashTree/>
            <ResponseAssertion guiclass="AssertionGui" testclass="ResponseAssertion" testname="bet3-应拒绝重复下注" enabled="true">
              <collectionProp name="Asserion.test_strings">
                <stringProp name="0">本局已下注</stringProp>
              </collectionProp>
              <stringProp name="Assertion.custom_message">不同幂等键不应在同一局重复下注</stringProp>
              <stringProp name="Assertion.test_field">Assertion.response_data</stringProp>
              <boolProp name="Assertion.assume_success">false</boolProp>
              <intProp name="Assertion.test_type">2</intProp>
            </ResponseAssertion>
            <hashTree/>
          </hashTree>
          <JSR223Assertion guiclass="TestBeanGUI" testclass="JSR223Assertion" testname="6-幂等orderNo断言" enabled="true">
            <stringProp name="cacheKey">true</stringProp>
            <stringProp name="filename"></stringProp>
            <stringProp name="parameters"></stringProp>
            <stringProp name="script">def o1 = vars.get('orderNo1')
def o2 = vars.get('orderNo2')
if (!o1 || !o2) {
    AssertionResult.setFailure(true)
    AssertionResult.setFailureMessage('orderNo1/orderNo2 为空: ' + o1 + ' / ' + o2)
} else if (o1 != o2) {
    AssertionResult.setFailure(true)
    AssertionResult.setFailureMessage('相同幂等键应返回相同 orderNo: ' + o1 + ' vs ' + o2)
}
</stringProp>
            <stringProp name="scriptLanguage">groovy</stringProp>
          </JSR223Assertion>
          <hashTree/>'''

old_bet = '''          <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="下注" enabled="true">
            <boolProp name="HTTPSampler.postBodyRaw">true</boolProp>
            <elementProp name="HTTPsampler.Arguments" elementType="Arguments">
              <collectionProp name="Arguments.arguments">
                <elementProp name="" elementType="HTTPArgument">
                  <boolProp name="HTTPArgument.always_encode">false</boolProp>
                  <stringProp name="Argument.value">{&#xd;
  &quot;tableId&quot;: ${tableId},&#xd;
  &quot;betAreas&quot;: [&#xd;
    {&#xd;
      &quot;area&quot;: &quot;BANKER&quot;,&#xd;
      &quot;amount&quot;: 100&#xd;
    }&#xd;
  ],&#xd;
  &quot;idempotentKey&quot;: &quot;JM-${__threadNum}-${__time(,)}&quot;&#xd;
}</stringProp>
                  <stringProp name="Argument.metadata">=</stringProp>
                </elementProp>
              </collectionProp>
            </elementProp>
            <stringProp name="HTTPSampler.domain"></stringProp>
            <stringProp name="HTTPSampler.port"></stringProp>
            <stringProp name="HTTPSampler.protocol"></stringProp>
            <stringProp name="HTTPSampler.contentEncoding"></stringProp>
            <stringProp name="HTTPSampler.path">/api/baccarat/bet</stringProp>
            <stringProp name="HTTPSampler.method">POST</stringProp>
            <boolProp name="HTTPSampler.follow_redirects">true</boolProp>
            <boolProp name="HTTPSampler.auto_redirects">false</boolProp>
            <boolProp name="HTTPSampler.use_keepalive">true</boolProp>
            <boolProp name="HTTPSampler.DO_MULTIPART_POST">false</boolProp>
            <stringProp name="HTTPSampler.embedded_url_re"></stringProp>
            <stringProp name="HTTPSampler.connect_timeout"></stringProp>
            <stringProp name="HTTPSampler.response_timeout"></stringProp>
          </HTTPSamplerProxy>
          <hashTree>
            <JSONPostProcessor guiclass="JSONPostProcessorGui" testclass="JSONPostProcessor" testname="bet-orderNo提取" enabled="true">
              <stringProp name="JSONPostProcessor.referenceNames">orderNo</stringProp>
              <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.orderNo</stringProp>
              <stringProp name="JSONPostProcessor.match_numbers">1</stringProp>
            </JSONPostProcessor>
            <hashTree/>
            <JSONPathAssertion guiclass="JSONPathAssertionGui" testclass="JSONPathAssertion" testname="JSON断言" enabled="false">
              <stringProp name="JSON_PATH">$.data.orderNo</stringProp>
              <stringProp name="EXPECTED_VALUE">0</stringProp>
              <boolProp name="JSONVALIDATION">true</boolProp>
              <boolProp name="EXPECT_NULL">false</boolProp>
              <boolProp name="INVERT">false</boolProp>
              <boolProp name="ISREGEX">true</boolProp>
            </JSONPathAssertion>
            <hashTree/>
          </hashTree>'''

if old_bet not in text:
    raise SystemExit('old bet block not found')

text = text.replace(old_bet, bet_block, 1)

# Disable debug sampler for cleaner exercise 6 run
text = text.replace(
    '<DebugSampler guiclass="TestBeanGUI" testclass="DebugSampler" testname="调试取样器" enabled="true">',
    '<DebugSampler guiclass="TestBeanGUI" testclass="DebugSampler" testname="调试取样器" enabled="false">',
    1,
)

out = Path(r"d:\sport\sportbet-test\jmeter\baccarat-exercise6-idempotent.jmx")
desktop = Path(r"C:\Users\estan\Desktop\baccarat-exercise6.jmx")
for p in (out, desktop):
    p.write_text(text, encoding="utf-8")
    print("written", p)
