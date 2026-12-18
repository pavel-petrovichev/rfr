package io.student.rangiffler.extension;

import io.student.rangiffler.annotation.User;
import io.student.rangiffler.fixture.UserFixture;
import io.student.rangiffler.model.TestUser;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

public class UserExtension implements ParameterResolver, BeforeEachCallback {

  private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(UserExtension.class);

  @Override
  public void beforeEach(ExtensionContext extensionContext) {
    Method testMethod = extensionContext.getRequiredTestMethod();
    Parameter[] parameters = testMethod.getParameters();
    for (int index = 0; index < parameters.length; index++) {
      User annotation = parameters[index].getAnnotation(User.class);
      if (annotation != null && supports(parameters[index].getType())) {
        extensionContext.getStore(NAMESPACE).put(index, new UserFixture(annotation.username(), annotation.password()));
      }
    }
  }

  @Override
  public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    return parameterContext.isAnnotated(User.class) && supports(parameterContext.getParameter().getType());
  }

  @Override
  public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    UserFixture fixture = extensionContext.getStore(NAMESPACE)
        .get(parameterContext.getIndex(), UserFixture.class);
    if (fixture == null) {
      throw new ParameterResolutionException("No test user prepared for parameter " + parameterContext.getIndex());
    }
    return parameterContext.getParameter().getType().equals(UserFixture.class) ? fixture : fixture.user();
  }

  private boolean supports(Class<?> parameterType) {
    return parameterType.equals(TestUser.class) || parameterType.equals(UserFixture.class);
  }
}
