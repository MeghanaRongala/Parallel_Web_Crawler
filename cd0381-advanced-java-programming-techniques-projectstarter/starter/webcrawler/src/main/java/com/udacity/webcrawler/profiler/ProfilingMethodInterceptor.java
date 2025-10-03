package com.udacity.webcrawler.profiler;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Instant;
import java.time.Duration;
import java.util.Objects;

/**
 * A method interceptor that profiles methods annotated with {@link Profiled}.
 */
final class ProfilingMethodInterceptor implements InvocationHandler {

  private final Clock clock;
  private final Object delegate;
  private final ProfilingState state;

  ProfilingMethodInterceptor(Clock clock, Object delegate, ProfilingState state) {
    this.clock = Objects.requireNonNull(clock);
    this.delegate = Objects.requireNonNull(delegate);
    this.state = Objects.requireNonNull(state);
  }

  @Override
  public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
    // Handle Object class methods (e.g., equals, hashCode)
    if (method.getDeclaringClass().equals(Object.class)) {
      return method.invoke(delegate, args);
    }

    // Check if the method is annotated with @Profiled
    boolean isProfiled = method.isAnnotationPresent(Profiled.class);
    Instant start = null;

    if (isProfiled) {
      start = clock.instant();
    }

    try {
      // Invoke the actual method on the delegate
      return method.invoke(delegate, args);
    } catch (Throwable t) {
      throw t.getCause() != null ? t.getCause() : t;
    } finally {
      if (isProfiled) {
        Duration duration = Duration.between(start, clock.instant());
        state.record(delegate.getClass(), method, duration);
      }
    }
  }
}
