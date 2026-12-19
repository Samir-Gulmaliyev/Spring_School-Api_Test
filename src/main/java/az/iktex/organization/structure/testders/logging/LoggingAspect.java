package az.iktex.organization.structure.testders.logging;

import az.iktex.organization.structure.testders.exception.BaseException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.IntStream;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    @Pointcut("within(az.iktex.organization.structure.testders.controller..*)")
    public void controllerLayer() {
    }

    @Pointcut("within(az.iktex.organization.structure.testders.service..*)")
    public void serviceLayer() {
    }

    @Around("controllerLayer() || serviceLayer()")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        boolean isController = isController(pjp);
        String target = pjp.getSignature().getDeclaringType().getSimpleName() + "." + pjp.getSignature().getName();
        String argsText = formatArgs(pjp);
        long start = System.currentTimeMillis();

        writeLog(isController, "--> {} args={}", target, argsText);

        try {
            Object result = pjp.proceed();
            long elapsed = System.currentTimeMillis() - start;
            writeLog(isController, "<-- {} ({} ms)", target, elapsed);
            return result;
        } catch (Throwable ex) {
            long elapsed = System.currentTimeMillis() - start;
            String detail = formatExceptionDetail(ex);
            writeLog(isController, "<x- {} ({} ms) {}", target, elapsed, detail);
            throw ex;
        }
    }

    private boolean isController(ProceedingJoinPoint pjp) {
        String pkg = pjp.getSignature().getDeclaringType().getPackageName();
        return pkg.contains(".controller");
    }

    private String formatArgs(ProceedingJoinPoint pjp) {
        Object[] args = pjp.getArgs();
        if (args == null || args.length == 0) {
            return "[]";
        }

        String[] paramNames = (pjp.getSignature() instanceof MethodSignature ms)
                ? ms.getParameterNames()
                : new String[0];

        String formatted = IntStream.range(0, args.length)
                .mapToObj(i -> isSensitiveParam(paramNames, i, args[i]) ? "***" : String.valueOf(args[i]))
                .reduce((a, b) -> a + ", " + b)
                .orElse("");

        return "[" + formatted + "]";
    }

    private boolean isSensitiveParam(String[] paramNames, int index, Object arg) {
        if (index < paramNames.length && paramNames[index] != null) {
            String name = paramNames[index].toLowerCase(Locale.ROOT);
            if (name.contains("password") || name.contains("secret") || name.contains("token")) {
                return true;
            }
        }
        if (arg != null) {
            String typeName = arg.getClass().getSimpleName().toLowerCase(Locale.ROOT);
            return typeName.contains("password") || typeName.contains("login");
        }
        return false;
    }

    private String formatExceptionDetail(Throwable ex) {
        String exType = ex.getClass().getSimpleName();
        if (ex instanceof BaseException baseEx) {
            return exType + ": " + baseEx.getErrorCode().getCode() + " " + baseEx.getErrorCode().getMessageKey()
                    + " args=" + Arrays.toString(baseEx.getArgs());
        }
        String msg = ex.getMessage();
        return (msg == null || msg.isBlank()) ? exType : exType + ": " + msg;
    }

    private void writeLog(boolean isController, String format, Object... values) {
        if (isController) {
            log.info(format, values);
        } else {
            log.debug(format, values);
        }
    }
}