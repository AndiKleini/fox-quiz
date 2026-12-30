package com.quizzler.api.config;

import javax.servlet.DispatcherType;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Answers every request without trainer access with an empty 401 before the controller is called,
 * unless the handler method is a {@link PublicEndpoint} (REQ_8).
 */
@Component
public class TrainerAccessInterceptor implements HandlerInterceptor {

    private final TrainerAccess trainerAccess;

    public TrainerAccessInterceptor(TrainerAccess trainerAccess) {
        this.trainerAccess = trainerAccess;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (isInternalErrorDispatch(request)
                // browsers send a preflight without cookies; it never reaches a controller
                || CorsUtils.isPreFlightRequest(request)
                || isPublic(handler)
                || trainerAccess.isGranted(request)) {
            return true;
        }
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        return false;
    }

    /** Otherwise the 404 of a public endpoint would become a 401 when its error body is rendered. */
    private static boolean isInternalErrorDispatch(HttpServletRequest request) {
        return request.getDispatcherType() == DispatcherType.ERROR;
    }

    private static boolean isPublic(Object handler) {
        return handler instanceof HandlerMethod method && method.hasMethodAnnotation(PublicEndpoint.class);
    }
}
