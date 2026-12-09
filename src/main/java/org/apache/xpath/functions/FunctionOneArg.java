/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
/*
 * $Id$
 */
package org.apache.xpath.functions;

import java.util.Vector;

import javax.xml.XMLConstants;
import javax.xml.transform.TransformerException;

import org.apache.xalan.res.XSLMessages;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xpath.Expression;
import org.apache.xpath.ExpressionOwner;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathVisitor;
import org.apache.xpath.axes.SelfIteratorNoPredicate;
import org.apache.xpath.compiler.Keywords;
import org.apache.xpath.composite.XPath3IdentityExpr;
import org.apache.xpath.composite.XPathSequenceTypeSupport;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathArray;

import xml.xpath31.processor.types.XSInteger;

/**
 * Base class for functions that accept one argument.
 * @xsl.usage advanced
 */
public class FunctionOneArg extends Function implements ExpressionOwner
{
  static final long serialVersionUID = -5180174180765609758L;    
  
  protected String m_arg_seq_type_str = null;
  
  private boolean m_arg_count_err = false;

  /**
   * Return the first argument passed to the function (at index 0).
   *
   * @return An expression that represents the first argument passed to the 
   *         function.
   */
  public Expression getArg0()
  {
    return m_arg0;
  }
  
  /**
   * Set an argument expression for a function.  This method is called by the 
   * XPath compiler.
   *
   * @param arg non-null expression that represents the argument.
   * @param argNum The argument number index.
   *
   * @throws WrongNumberArgsException If the argNum parameter is greater than 0.
   */
  public void setArg(Expression arg, int argNum)
          throws WrongNumberArgsException
  {

    if (0 == argNum)
    {
      m_arg0 = arg;
      arg.exprSetParent(this);
    }
    else {
      m_arg_count_err = true;
      reportWrongNumberArgs();
    }
  }

  /**
   * Check that the number of arguments passed to this function is correct. 
   *
   *
   * @param argNum The number of arguments that is being passed to the function.
   *
   * @throws WrongNumberArgsException
   */
  public void checkNumberArgs(int argNum) throws WrongNumberArgsException
  {
    if (argNum != 1)
      reportWrongNumberArgs();
  }

  /**
   * Constructs and throws a WrongNumberArgException with the appropriate
   * message for this function object.
   *
   * @throws WrongNumberArgsException
   */
  protected void reportWrongNumberArgs() throws WrongNumberArgsException {
      throw new WrongNumberArgsException(XSLMessages.createXPATHMessage("one", null));
  }
  
  protected boolean isArgCountErr() {
      return m_arg_count_err;
  }
  
  /**
   * Tell if this expression or it's subexpressions can traverse outside 
   * the current subtree.
   * 
   * @return true if traversal outside the context node's subtree can occur.
   */
   public boolean canTraverseOutsideSubtree()
   {
    return m_arg0.canTraverseOutsideSubtree();
   }
   
  /**
   * This function is used to fixup variables from QNames to stack frame 
   * indexes at stylesheet build time.
   * @param vars List of QNames that correspond to variables.  This list 
   * should be searched backwards for the first qualified name that 
   * corresponds to the variable reference qname.  The position of the 
   * QName in the vector from the start of the vector will be its position 
   * in the stack frame (but variables above the globalsTop value will need 
   * to be offset to the current stack frame).
   */
  public void fixupVariables(java.util.Vector vars, int globalsSize)
  {
    if (null != m_arg0)
      m_arg0.fixupVariables(vars, globalsSize);
  }
  
  /**
   * @see org.apache.xpath.XPathVisitable#callVisitors(ExpressionOwner, XPathVisitor)
   */
  public void callArgVisitors(XPathVisitor visitor)
  {
  	if (null != m_arg0)
  		m_arg0.callVisitors(this, visitor);
  }


  /**
   * @see ExpressionOwner#getExpression()
   */
  public Expression getExpression()
  {
    return m_arg0;
  }

  /**
   * @see ExpressionOwner#setExpression(Expression)
   */
  public void setExpression(Expression exp)
  {
  	exp.exprSetParent(this);
  	m_arg0 = exp;
  }
  
  /**
   * @see Expression#deepEquals(Expression)
   */
  public boolean deepEquals(Expression expr)
  {
  	if (!super.deepEquals(expr))
  		return false;
  		
  	if (null != m_arg0)
  	{
  		if (null == ((FunctionOneArg)expr).m_arg0)
  			return false;
  			
  		if (!m_arg0.deepEquals(((FunctionOneArg)expr).m_arg0))
  			return false;
  	}
  	else if (null != ((FunctionOneArg)expr).m_arg0)
  		return false;

  	return true;
  }
  
  /**
   * Method definition, to evaluate XPath 3.1 function 
   * argument's effective xdm value.
   *  
   * @param argExpr                          An XPath compiled expression object, 
   *                                         corresponding to XPath function argument.
   * @param xctxt                            An XPath context object
   * @return                                 An XPath 3.1 function's evaluated argument's 
   *                                         xdm value.
   * @throws TransformerException
   */
  protected XObject getFunctionArgEffectiveValue(Expression argExpr, XPathContext xctxt) throws TransformerException {
	  
	  XObject result = null;
	  
	  if (argExpr.exprGetParent() instanceof FuncAbs) {	  
		  if (argExpr instanceof XSL3ConstructorOrExtensionFunction) {
			  XSL3ConstructorOrExtensionFunction xsl3ConstrExtFunc = (XSL3ConstructorOrExtensionFunction)argExpr;

			  String funcName = xsl3ConstrExtFunc.getFunctionName();
			  String funcNs = xsl3ConstrExtFunc.getNamespace();

			  Vector vector1 = xsl3ConstrExtFunc.getArgVector();
			  String xsConsFuncArgStr = null;

			  if ((vector1 != null) && (vector1.size() == 1)) {
				  Expression expr1 = (Expression)(vector1.get(0));			
				  XObject xObj = expr1.execute(xctxt); 
				  xsConsFuncArgStr = XslTransformEvaluationHelper.getStrVal(xObj);

			  }

			  if ((XMLConstants.W3C_XML_SCHEMA_NS_URI).equals(funcNs)) {
				  if ((Keywords.XS_INT).equals(funcName)) {
					 String xsIntMinInclusive = XPathSequenceTypeSupport.XmlSchemaBuiltinNumericType.Int.MIN_INCLUSIVE + "";					 
					 
					 if ((xsConsFuncArgStr != null) && xsIntMinInclusive.equals(xsConsFuncArgStr)) {
						result = new XSInteger(xsConsFuncArgStr);						
					 }
				  }
			  }		 		 
		  }
      }
	  
	  if (result == null) {
		  if (argExpr instanceof SelfIteratorNoPredicate) {
			  XObject contextItem = xctxt.getXPath3ContextItem();

			  if (contextItem != null) {
				  result = contextItem;  
			  }
			  else {
				  result = argExpr.execute(xctxt); 
			  }
		  }
		  else {  
			  result = argExpr.execute(xctxt);
		  }
	  }
	  
	  return result;
  }
  
  /**
   * Method definition, to normalize the supplied xdm array,
   * to be able to use for XPath 3.1 array, functions from namespace
   * http://www.w3.org/2005/xpath-functions/array.
   * 
   * @param xpathArr                       The supplied xdm array, object
   *                                       instance.
   * @return                               The normalized, xdm array
   */
  protected XPathArray getNormalizedXdmArray(XPathArray xpathArr) {

 	 XPathArray result = new XPathArray();

 	 int size2 = xpathArr.size();
 	 
 	 for (int idx = 0; idx < size2; idx++) {
 		 XObject xObj = xpathArr.get(idx);
 		 
 		 if (xObj instanceof XPathArray) {
 			 if (((XPathArray)xObj).size() > 0) {
 				 result.add(xObj);  
 			 }
 		 }
 		 else {
 			 result.add(xObj);  
 		 }
 	 }
 	 
 	 result.setIsCurlyArrayConsSrc(xpathArr.getIsCurlyArrayConsSrc());

 	 return result;
  }
  
  /**
   * Method definition, to check whether the supplied xdm array 
   * is empty, to be able to use for XPath 3.1 array, functions 
   * from namespace http://www.w3.org/2005/xpath-functions/array.
   * 
   * @param xpathArr                       The supplied xdm array, object
   *                                       instance.
   * @return                               Boolean value true or false
   */
  protected boolean isXdmArrayEmpty(XPathArray xpathArr) {

 	  boolean result = false;

 	  if (xpathArr.size() == 0) {
 		  result = true;	
 	  }

 	  return result;
   }

   public String getArgSeqTypeStr() {
	   return m_arg_seq_type_str;
   }

   public void setArgSeqTypeStr(String argSeqTypeStr) {
	   this.m_arg_seq_type_str = argSeqTypeStr;
   }

}
