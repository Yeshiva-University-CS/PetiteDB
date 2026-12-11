package edu.yu.dbimpl.parse;

/** An unchecked exception that indicates that the parser or lexer ran into
 * trouble
 *
 * @author Avraham Leff
 */

public class BadSyntaxException extends RuntimeException {
  public BadSyntaxException() { super(); }

  public BadSyntaxException(final String msg) { super(msg); }

  public BadSyntaxException(final String msg, final Throwable t) { super(msg, t); }  
}
