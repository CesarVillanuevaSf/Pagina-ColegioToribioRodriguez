package com.utp.Proyecto_ColegioToribio.config;

import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component 
public class LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler{
    public LoginSuccessHandler(){
        super("/panel");
        setAlwaysUseDefaultTargetUrl(true);
    }
}
