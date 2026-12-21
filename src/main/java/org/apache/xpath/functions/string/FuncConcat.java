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
package org.apache.xpath.functions.string;

import javax.xml.transform.TransformerException;

import org.apache.xalan.res.XSLMessages;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xpath.Expression;
import org.apache.xpath.XPathContext;
import org.apache.xpath.axes.SelfIteratorNoPredicate;
import org.apache.xpath.composite.XPath3NamedFunctionReference;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.FunctionMultiArgs;
import org.apache.xpath.functions.WrongNumberArgsException;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XString;

import xml.xpath31.processor.types.XSAnyType;
import xml.xpath31.processor.types.XSUntyped;
import xml.xpath31.processor.types.XSUntypedAtomic;

/**
 * Implementation of an XPath 3.1 function fn:concat.
 * 
 * @xsl.usage advanced
 */
public class FuncConcat extends FunctionMultiArgs
{
	static final long serialVersionUID = 1737228885202314413L;
	
	/**
	 * Class constructor.
	 */
	public FuncConcat() {
		m_min_arity = 2;
		m_max_arity = Integer.MAX_VALUE - 1;
	}

	/**
	 * Evaluate the function. The function must return a valid object.
	 * 
	 * @param xctxt                        An XPath context object
	 * @return                             A valid XObject
	 *
	 * @throws javax.xml.transform.TransformerException
	 */
	public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException
	{

		StringBuffer sb = new StringBuffer();        

		// Compiler says we must have at least two arguments
		sb.append(inspectXPathSelfAxesExpression(m_arg0, xctxt));
		sb.append(inspectXPathSelfAxesExpression(m_arg1, xctxt));

		if (m_arg2 != null) {
			sb.append(inspectXPathSelfAxesExpression(m_arg2, xctxt));
		}

		if (m_args != null) {
			for (int idx = 0; idx < m_args.length; idx++) {
				sb.append(inspectXPathSelfAxesExpression(m_args[idx], xctxt));
			} 
		}
		
		String str1 = sb.toString();

		return new XString(str1);
	}

	/**
	 * Check that the number of arguments passed to this function is correct.
	 *
	 * @param argNum The number of arguments that is being passed to the function.
	 *
	 * @throws WrongNumberArgsException
	 */
	public void checkNumberArgs(int argNum) throws WrongNumberArgsException
	{
		if (argNum < 2)
			reportWrongNumberArgs();
	}

	/**
	 * Constructs and throws a WrongNumberArgException with the appropriate
	 * message for this function object.
	 *
	 * @throws WrongNumberArgsException
	 */
	protected void reportWrongNumberArgs() throws WrongNumberArgsException {
		throw new WrongNumberArgsException(XSLMessages.createXPATHMessage("gtone", null));
	}

	/**
	 * When, an XPath expression's pattern string is ".", the evaluation result of 
	 * XPath expression, is the string value of XPath context item.
	 * 
	 * Other than, handling an XPath expression that has a pattern string as ".", 
	 * this method does few of other things as well. 
	 */
	private String inspectXPathSelfAxesExpression(Expression expr, XPathContext xctxt) 
																					throws TransformerException {
		String result = null;

		if (expr instanceof XPath3NamedFunctionReference) {
		   throw new TransformerException("FOTY0013 : XPath function 'concat' requires xdm atomic values as "
		   		                                                                       + "its argument. The supplied "
		   		                                                                       + "argument value is an xdm function item.");
		}
		
		if (expr instanceof SelfIteratorNoPredicate) {
			XObject xpath3ContextItem = xctxt.getXPath3ContextItem();    	  
			if (xpath3ContextItem != null) {
				result = XslTransformEvaluationHelper.getStrVal(xpath3ContextItem);
			}
			else {
				XObject xObj = expr.execute(xctxt);
				result = XslTransformEvaluationHelper.getStrVal(xObj);   
			}
		}
		else if (expr instanceof Function) {
			XObject evalResult = ((Function)expr).execute(xctxt);
			result = XslTransformEvaluationHelper.getStrVal(evalResult);
		}
		else if (expr instanceof XSUntyped || expr instanceof XSUntypedAtomic) {
			result = ((XSAnyType)expr).stringValue();
		}
		else {
			XObject xObj = expr.execute(xctxt);
			result = XslTransformEvaluationHelper.getStrVal(xObj);
		}

		return result;      
	}
 
}
