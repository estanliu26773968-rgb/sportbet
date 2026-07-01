from pathlib import Path
import re

src = Path(r"C:\Users\estan\Desktop\01-health-check.bak.jmx")
text = src.read_text(encoding="utf-8")

text = text.replace(
    '<stringProp name="JSONPostProcessor.referenceNames">accessToken</stringProp>\n            <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.accessToken</stringProp>',
    '<stringProp name="JSONPostProcessor.referenceNames">accessToken;userId</stringProp>\n            <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.accessToken;$.data.userInfo.userId</stringProp>',
    1,
)
text = text.replace(
    '  &quot;userId&quot;: 2066785885692751874,&#xd;',
    '  &quot;userId&quot;: ${userId},&#xd;',
    1,
)

idx = text.index('testname="业务" enabled="true"')
business = text[idx:]
business = business.replace('testname="JSON提取器"', 'testname="tableId提取器"', 1)
business = business.replace('testname="JSON提取器"', 'testname="round-status提取"', 1)
text = text[:idx] + business

step4_pat = re.compile(
    r'        <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="4\.当前局" enabled="true">.*?</hashTree>\n',
    re.S,
)
debug_pat = re.compile(
    r'        <DebugSampler guiclass="TestBeanGUI" testclass="DebugSampler" testname="调试取样器" enabled="true">.*?</hashTree>\n',
    re.S,
)
step4_match = step4_pat.search(text)
debug_match = debug_pat.search(text)
if not step4_match or not debug_match:
    raise SystemExit("patterns not found")

new_step4 = '''        <HTTPSamplerProxy guiclass="HttpTestSampleGui" testclass="HTTPSamplerProxy" testname="4.当前局" enabled="true">
          <elementProp name="HTTPsampler.Arguments" elementType="Arguments" guiclass="HTTPArgumentsPanel" testclass="Arguments" testname="用户定义的变量" enabled="true">
            <collectionProp name="Arguments.arguments"/>
          </elementProp>
          <stringProp name="HTTPSampler.domain"></stringProp>
          <stringProp name="HTTPSampler.port"></stringProp>
          <stringProp name="HTTPSampler.protocol"></stringProp>
          <stringProp name="HTTPSampler.contentEncoding"></stringProp>
          <stringProp name="HTTPSampler.path">/api/baccarat/round/${tableId}</stringProp>
          <stringProp name="HTTPSampler.method">GET</stringProp>
          <boolProp name="HTTPSampler.follow_redirects">true</boolProp>
          <boolProp name="HTTPSampler.auto_redirects">false</boolProp>
          <boolProp name="HTTPSampler.use_keepalive">true</boolProp>
          <boolProp name="HTTPSampler.DO_MULTIPART_POST">false</boolProp>
          <stringProp name="HTTPSampler.embedded_url_re"></stringProp>
          <stringProp name="HTTPSampler.connect_timeout"></stringProp>
          <stringProp name="HTTPSampler.response_timeout"></stringProp>
        </HTTPSamplerProxy>
        <hashTree>
          <HeaderManager guiclass="HeaderPanel" testclass="HeaderManager" testname="round-auth头" enabled="true">
            <collectionProp name="HeaderManager.headers">
              <elementProp name="" elementType="Header">
                <stringProp name="Header.name">Authorization</stringProp>
                <stringProp name="Header.value">Bearer ${accessToken}</stringProp>
              </elementProp>
            </collectionProp>
          </HeaderManager>
          <hashTree/>
          <JSR223PostProcessor guiclass="TestBeanGUI" testclass="JSR223PostProcessor" testname="round变量提取" enabled="true">
            <stringProp name="scriptLanguage">groovy</stringProp>
            <stringProp name="parameters"></stringProp>
            <stringProp name="filename"></stringProp>
            <stringProp name="cacheKey">true</stringProp>
            <stringProp name="script">import groovy.json.JsonSlurper
def json = new JsonSlurper().parseText(prev.getResponseDataAsString())
if (json?.data != null) {
    vars.put('roundId', String.valueOf(json.data.roundId))
    vars.put('roundStatus', String.valueOf(json.data.status))
}
</stringProp>
          </JSR223PostProcessor>
          <hashTree/>
        </hashTree>
'''

text = text[: step4_match.start()] + text[step4_match.end() :]
debug_match = debug_pat.search(text)
debug_block = debug_match.group(0)
text = text[: debug_match.start()] + text[debug_match.end() :]

marker = 'testname="tableId提取器"'
pos = text.index(marker)
close = text.index("        </hashTree>\n", pos)
insert_at = close + len("        </hashTree>\n")
text = text[:insert_at] + new_step4 + debug_block + text[insert_at:]

text = text.replace('testname="5.如果（If）控制器" enabled="false"', 'testname="5.如果（If）控制器" enabled="true"', 1)
text = text.replace('testname="下注" enabled="false"', 'testname="下注" enabled="true"', 1)
text = text.replace(
    '''            <JSONPostProcessor guiclass="JSONPostProcessorGui" testclass="JSONPostProcessor" testname="JSON提取器" enabled="false">
              <stringProp name="JSONPostProcessor.referenceNames">orderNo</stringProp>
              <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.orderNo</stringProp>
              <stringProp name="JSONPostProcessor.match_numbers"></stringProp>
            </JSONPostProcessor>''',
    '''            <JSONPostProcessor guiclass="JSONPostProcessorGui" testclass="JSONPostProcessor" testname="bet-orderNo提取" enabled="true">
              <stringProp name="JSONPostProcessor.referenceNames">orderNo</stringProp>
              <stringProp name="JSONPostProcessor.jsonPathExprs">$.data.orderNo</stringProp>
              <stringProp name="JSONPostProcessor.match_numbers">1</stringProp>
            </JSONPostProcessor>''',
    1,
)

for target in [
    Path(r"C:\Users\estan\Desktop\01-health-check.jmx"),
    Path(r"d:\sport\sportbet-test\jmeter\baccarat-exercise5.jmx"),
]:
    target.write_text(text, encoding="utf-8")
    print("written", target)
