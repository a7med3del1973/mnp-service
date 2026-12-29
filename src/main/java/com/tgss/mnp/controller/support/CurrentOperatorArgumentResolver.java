package com.tgss.mnp.controller.support;

import com.tgss.mnp.exception.MissingOrganizationHeaderException;
import com.tgss.mnp.exception.UnknownOrganizationException;
import com.tgss.mnp.model.MobileOperator;
import com.tgss.mnp.repository.MobileOperatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

@Component
@RequiredArgsConstructor
public class CurrentOperatorArgumentResolver implements HandlerMethodArgumentResolver {

    public static final String ORGANIZATION_HEADER = "organization";

    private final MobileOperatorRepository operatorRepository;

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentOperator.class)
                && MobileOperator.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public MobileOperator resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String organizationKey = webRequest.getHeader(ORGANIZATION_HEADER);
        if (!StringUtils.hasText(organizationKey)) {
            throw new MissingOrganizationHeaderException();
        }
        return operatorRepository.findByOrganizationKey(organizationKey)
                .orElseThrow(UnknownOrganizationException::new);
    }
}
