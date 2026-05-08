// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** 访问指定 deployKey 下的静态资源（实际由 iframe 直接请求，此函数仅为类型完整保留）GET /static/${param0}/&#42;&#42; */
export async function serveStaticResource(
  // 叠加生成的 Param 类型 (非 body 参数 swagger 默认没有生成对象)
  params: API.serveStaticResourceParams,
  options?: { [key: string]: any },
) {
  const { deployKey: param0, ...queryParams } = params
  return request<string>(`/static/${param0}/**`, {
    method: 'GET',
    params: { ...queryParams },
    ...(options || {}),
  })
}
