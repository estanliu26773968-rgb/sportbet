/** 代理接口无权限 / 非代理用户 */
export function isAgentAccessDenied(error) {
  const code = error?.code ?? error?.response?.data?.code
  if (code === 2002) {
    return true
  }
  const message = error?.message ?? error?.response?.data?.message ?? ''
  return message.includes('非代理') || message.includes('无权限')
}
