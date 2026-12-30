package io.github.hpsocket.soa.framework.web.advice;

import io.github.hpsocket.soa.framework.core.mdc.MdcAttr;
import io.github.hpsocket.soa.framework.core.util.GeneralHelper;
import io.github.hpsocket.soa.framework.core.util.Result;
import io.github.hpsocket.soa.framework.web.model.RequestAttribute;
import io.github.hpsocket.soa.framework.web.support.WebServerHelper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

import static io.github.hpsocket.soa.framework.web.support.WebServerHelper.*;
import static org.springframework.web.context.request.ServletRequestAttributes.SCOPE_REQUEST;

/** <b>HTTP 请求上下文</b> */
public class RequestContext
{
    public static final ServletRequestAttributes getServletRequestAttributes()
    {
        return ((ServletRequestAttributes)RequestContextHolder.getRequestAttributes());
    }
    
    public static final HttpServletRequest getServletRequest()
    {
        return getServletRequestAttributes().getRequest();
    }

    public static final HttpServletResponse getServletResponse()
    {
        return getServletRequestAttributes().getResponse();
    }

    public static final RequestAttribute getRequestAttribute()
    {
        return getAttribute(REQUEST_ATTRIBUTE_CONTEXT);
    }
    
    public static final void setRequestAttribute(RequestAttribute attribute)
    {
        setAttribute(REQUEST_ATTRIBUTE_CONTEXT, attribute);
    }
    
    public static final void removeRequestAttribute()
    {
        removeAttribute(REQUEST_ATTRIBUTE_CONTEXT);
    }
    
    @SuppressWarnings("unchecked")
    public static final <T> T getAttribute(String name)
    {
        ServletRequestAttributes servletRequestAttributes = getServletRequestAttributes();
        if(servletRequestAttributes == null)
            return null;

        return (T)servletRequestAttributes.getAttribute(name, SCOPE_REQUEST);
    }

    static final <T> void setAttribute(String name, T value)
    {
        ServletRequestAttributes servletRequestAttributes = getServletRequestAttributes();
        if(servletRequestAttributes == null)
            return;

        servletRequestAttributes.setAttribute(name, value, SCOPE_REQUEST);
    }
    
    public static final void removeAttribute(String name)
    {
        getServletRequestAttributes().removeAttribute(name, SCOPE_REQUEST);
    }

    private static final <T> T getRequestAttributeValueOrDefault(RequestAttribute attribute, Function<RequestAttribute, T> func, T defaultValue)
    {
        return attribute != null ? func.apply(attribute) : defaultValue;
    }

    private static final <T> T getRequestAttributeValue(RequestAttribute attribute, Function<RequestAttribute, T> func)
    {
        return getRequestAttributeValueOrDefault(attribute, func, null);
    }

    private static final <T> void setRequestAttributeValue(RequestAttribute attribute, BiConsumer<RequestAttribute, T> consumer, T value)
    {
        if(attribute != null)
            consumer.accept(attribute, value);
    }

    public static final String getAppCode()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getAppCode, "");
    }

    public static final String getSrcAppCode()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getSrcAppCode, "");
    }

    public static final String getToken()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getToken, "");
    }

    public static final String getRegion()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getRegion, "");
    }

    public static final String getLanguage()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getLanguage, "");
    }

    public static final String getVersion()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getVersion, "");
    }

    public static final String getExtra()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getExtra, "");
    }

    public static final String getRequestId()
    {
        String requestId = MDC.get(MdcAttr.MDC_REQUEST_ID_KEY);
        if(GeneralHelper.isStrNotEmpty(requestId))
            return requestId;

        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getRequestId, "");
    }

    public static final String getSessionId()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getSessionId, "");
    }

    public static final String getClientId()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getClientId, "");
    }

    public static final String getClientAddr()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getClientAddr, "");
    }

    public static final String getRequestUri()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getRequestUri, "");
    }

    public static final String getRequestPath()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getRequestPath, "");
    }

    public static final String getRequestMethod()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getRequestMethod, "");
    }

    public static final Map<String, String> getRequestParams()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getRequestParams, Map.of());
    }

    public static final Long getGroupId()
    {
        return getRequestAttributeValue(getRequestAttribute(), RequestAttribute::getGroupId);
    }

    public static final Long getUserId()
    {
        return getRequestAttributeValue(getRequestAttribute(), RequestAttribute::getUserId);
    }

    public static final String getUserName()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getUserName, "");
    }

    public static final Object getUserData()
    {
        return getRequestAttributeValue(getRequestAttribute(), RequestAttribute::getUserData);
    }

    public static final void  setUserData(Object userData)
    {
        setRequestAttributeValue(getRequestAttribute(), RequestAttribute::setUserData, userData);
    }

    public static final String getPermission()
    {
        return getRequestAttributeValueOrDefault(getRequestAttribute(), RequestAttribute::getPermission, "");
    }
    
    public static final Object getBody()
    {
        return getRequestAttributeValue(getRequestAttribute(), RequestAttribute::getBody);
    }
    
    static final void setBody(Object body)
    {
        setRequestAttributeValue(getRequestAttribute(), RequestAttribute::setBody, body);
    }
    
    public static final void setServletResponseStatus(int sc)
    {
        getServletResponse().setStatus(sc);
    }
    
    public static final void sendServletResponseError(int sc, String sm) throws IOException
    {
        getServletResponse().sendError(sc, sm);
    }

    public static final void setUser(Long userId, String userName)
    {
        RequestAttribute reqAttr = getRequestAttribute();
        reqAttr.setUserId(userId);
        reqAttr.setUserName(userName);
        MDC.put(MdcAttr.MDC_USER_ID_KEY, GeneralHelper.safeString(userId));
        MDC.put(MdcAttr.MDC_USER_NAME_KEY, userName);
    }
    
    public static final RequestAttribute parseRequestAttribute(HttpServletRequest request, HttpServletResponse response)
    {
        Map<String, String> reqInfos = parseRequestInfo(request);
        
        String appCode      = parseRequestField(request, reqInfos, HEADER_APP_CODE, false);
        String srcAppCode   = parseRequestField(request, reqInfos, HEADER_SRC_APP_CODE, false);
        String region       = parseRequestField(request, reqInfos, HEADER_REGION, false);
        String language     = parseRequestField(request, reqInfos, HEADER_LANGUAGE, false);
        String version      = parseRequestField(request, reqInfos, HEADER_VERSION, false);
        String extra        = parseRequestField(request, reqInfos, HEADER_EXTRA, false);
        String token        = parseRequestField(request, reqInfos, HEADER_TOKEN, true);
        String groupId      = parseRequestField(request, reqInfos, HEADER_GROUP_ID, false);
        String sessionId    = parseRequestField(request, reqInfos, HEADER_SESSION_ID, true);
        String requestId    = parseRequestField(request, reqInfos, HEADER_REQUEST_ID, false);
        String clientId     = parseRequestField(request, reqInfos, HEADER_CLIENT_ID, false);
        
        if(GeneralHelper.isStrEmpty(clientId))
        {
            if(checkUserAgent(getUserAgent(request)))
            {
                Result<Boolean, ?> clientCookieRS = checkClientCookie(request);
                
                if(clientCookieRS.getFlag())
                {
                    clientId = ((Cookie)clientCookieRS.getValue()).getValue();
                }
                else
                {
                    ResponseCookie cookie = ((ResponseCookie)clientCookieRS.getValue());
                    clientId = cookie.getValue();
                    
                    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
                }          
            }
        }
        
        if(GeneralHelper.isStrEmpty(requestId))
            requestId = WebServerHelper.randomUUID();

        RequestAttribute reqAttr = new RequestAttribute(appCode, srcAppCode, token,
                                                        clientId, requestId, sessionId,
                                                        GeneralHelper.str2Long(groupId))
                                                        .parseBasicRequestAttributes(request);
        reqAttr.setRegion(region);
        reqAttr.setLanguage(language);
        reqAttr.setVersion(version);
        reqAttr.setExtra(extra);

        setRequestAttribute(reqAttr);
        
        return reqAttr;
    }


}
