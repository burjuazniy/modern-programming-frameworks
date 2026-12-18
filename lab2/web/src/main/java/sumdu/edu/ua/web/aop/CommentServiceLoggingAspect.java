package sumdu.edu.ua.web.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** A pointcut with a wrong class name matches nothing without any error, so CommentDeleteTest checks the log lines. */
@Aspect
@Component
@Order(2)
public class CommentServiceLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(CommentServiceLoggingAspect.class);

    @Around("execution(* ua.sumdu.frameworks.catalog.core.service.CommentService.delete(..))"
            + " && args(bookId, commentId, ..)")
    public Object logDeleteCall(ProceedingJoinPoint pjp, long bookId, long commentId) throws Throwable {
        long start = System.nanoTime();
        log.info("Calling CommentService.delete(bookId={}, commentId={})", bookId, commentId);
        try {
            Object result = pjp.proceed();
            log.info("CommentService.delete(bookId={}, commentId={}) finished in {} ms",
                    bookId, commentId, ServiceTimingAspect.millisSince(start));
            return result;
        } catch (Exception e) {
            log.warn("CommentService.delete(bookId={}, commentId={}) failed in {} ms: {}",
                    bookId, commentId, ServiceTimingAspect.millisSince(start), e.getMessage());
            throw e;
        }
    }
}
