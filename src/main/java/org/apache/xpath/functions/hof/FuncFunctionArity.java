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
package org.apache.xpath.functions.hof;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import javax.xml.XMLConstants;
import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.ElemVariable;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xml.utils.QName;
import org.apache.xpath.Expression;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathStaticContext;
import org.apache.xpath.axes.SelfIteratorNoPredicate;
import org.apache.xpath.compiler.FunctionTable;
import org.apache.xpath.compiler.Keywords;
import org.apache.xpath.composite.XPathNamedFunctionReference;
import org.apache.xpath.functions.FuncPeriod;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.FunctionDef1Arg;
import org.apache.xpath.functions.XSL3ConstructorOrExtensionFunction;
import org.apache.xpath.functions.XSL3FunctionService;
import org.apache.xpath.functions.XSLFunctionBuilder;
import org.apache.xpath.functions.string.FuncConcat;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XBoolean;
import org.apache.xpath.objects.XBooleanStatic;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathArray;
import org.apache.xpath.objects.XPathInlineFunction;
import org.apache.xpath.objects.XPathInlineFunctionParameter;
import org.apache.xpath.objects.XPathMap;
import org.apache.xpath.objects.XString;
import org.apache.xpath.operations.Variable;
import org.apache.xpath.patterns.NodeTest;

import xml.xpath31.processor.types.XSAnyAtomicType;
import xml.xpath31.processor.types.XSInteger;

/**
 * Implementation of an XPath 3.1 function fn:function-arity.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class FuncFunctionArity extends FunctionDef1Arg
{
	
	private static final long serialVersionUID = 8093916820370748865L;
	
	final short FUNC_ARITY_NOT_KNOWN = -1; 

	/**
	 * Class constructor.
	 */
	public FuncFunctionArity() {
		m_arity = new Short[] { 1 };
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
		XObject result = null;
		
		SourceLocator srcLocator = xctxt.getSAXLocator();
		
		XObject xObjArg = getFunctionArgEffectiveValue(m_arg0, xctxt);
		
		if (xObjArg instanceof ResultSequence) {
		   ResultSequence rSeq = (ResultSequence)xObjArg;
		   int size1 = rSeq.size();
		   
		   if (size1 == 1) {
			  xObjArg = rSeq.item(0);  
		   }
		   else {
			  throw new TransformerException("XPTY0004 : An XPath 3.1 function 'function-arity' first "
			  		                                                                           + "argument's required cardinality is one.", srcLocator); 
		   }
		}
		
		if ((xObjArg instanceof XSAnyAtomicType) || (xObjArg instanceof XNumber) 
				                                 || (xObjArg instanceof XString) || (xObjArg instanceof XBoolean) 
				                                 || (xObjArg instanceof XBooleanStatic) 
				                                 || ((xObjArg instanceof XMLNodeCursorImpl) && !(m_arg0 instanceof NodeTest))
				                                 || (xObjArg instanceof XPathMap) || (xObjArg instanceof XPathArray)) {
			throw new TransformerException("XPTY0004 : An XPath 3.1 function 'function-arity' requires an argument with type function item.", srcLocator);
		}
				
		if (m_arg0 instanceof Variable) {
		   Variable var1 = (Variable)m_arg0;
		   
		   Expression selectExpr = null;
		   ElemVariable elemVariable = var1.getElemVariable();
		   
		   if (elemVariable != null) {
			  org.apache.xpath.XPath xpathSelectExpr = elemVariable.getSelect();
			  selectExpr = xpathSelectExpr.getExpression();
		   }
		   else {
			   Map<QName,XObject> xpathVarMap = xctxt.getXPathVarMap();
			   
			   QName varQName = var1.getQName();
			   
			   XObject varValue = xpathVarMap.get(varQName);
			   
			   if (varValue != null) {
				   Object obj1 = varValue.object();
				   
				   if (obj1 instanceof Function) {
					   Function func1 = (Function)obj1;					   
					   
					   if ((func1 instanceof FuncConcat) || (func1 instanceof FuncPeriod)) {
						  result = new XSInteger(func1.getFuncArgCount() + ""); 
					   }
					   else {
						  short arity = (func1.getArity())[0];
						  
					      result = new XSInteger(arity + "");
					   }
					   
					   return result;
				   }
			   }
		   }
		   
		   XObject xObj = var1.execute(xctxt);
		   
		   if (xObj instanceof XPathNamedFunctionReference) {
			   XPathNamedFunctionReference xpathNamedFunctionReference = (XPathNamedFunctionReference)xObj;
			   
			   result = getFunctionArityXPathNamedFuncReference(xpathNamedFunctionReference, xctxt);
		   }
		   else if ((selectExpr != null) && (selectExpr instanceof NodeTest)) {			   
			   ElemFunction elemFunction = XslTransformEvaluationHelper.getElemFunctionFromNodeTestExpression((NodeTest)selectExpr, 
					                                                                                                              srcLocator);
			   if (elemFunction != null) {
				   short funcArity = elemFunction.getArity();
				   
				   result = new XSInteger(String.valueOf(funcArity));
			   }
			   else {
				   NodeTest nodeTest = (NodeTest)selectExpr;
				   String funcNameRefStr = getFunctionNameRefStrValue(nodeTest); 
				   
				   throw new TransformerException("XPST0017 : An XSL function declaration for function reference " + funcNameRefStr 
						                                                                                           + " not found.", srcLocator);  
			   }
		   }
		   else if (xObj instanceof XPathInlineFunction) {
			   XPathInlineFunction xpathInlineFunction = (XPathInlineFunction)xObj;
			   List<XPathInlineFunctionParameter> funcParamList = xpathInlineFunction.getFuncParamList();
			   
			   result = new XSInteger(String.valueOf(funcParamList.size()));
		   }
		}
		else if (m_arg0 instanceof XPathNamedFunctionReference) {
		   XPathNamedFunctionReference xpathNamedFunctionReference = (XPathNamedFunctionReference)m_arg0;
		   
		   result = getFunctionArityXPathNamedFuncReference(xpathNamedFunctionReference, xctxt);
		}
		else if (xObjArg instanceof XPathNamedFunctionReference) {
		   XPathNamedFunctionReference xpathNamedFunctionReference = (XPathNamedFunctionReference)xObjArg;
			   
		   result = getFunctionArityXPathNamedFuncReference(xpathNamedFunctionReference, xctxt);
		}
		
		if(m_arg0 instanceof SelfIteratorNoPredicate) {
		   XObject xctxtItem = xctxt.getXPath3ContextItem();
		   
		   if (xctxtItem != null) {
			  if (xctxtItem instanceof XPathInlineFunction) {
				 XPathInlineFunction xpathInlineFunction = (XPathInlineFunction)xctxtItem;				 
				 int arity = (xpathInlineFunction.getFuncParamList()).size();
				 
				 result = new XSInteger(arity + "");
				 
				 return result;
			  }
		   }
		}
		
		if (m_arg0 instanceof NodeTest) {		
			ElemFunction elemFunction = XslTransformEvaluationHelper.getElemFunctionFromNodeTestExpression((NodeTest)m_arg0, 
					                                                                                                       srcLocator);			
			if (elemFunction != null) {
			   short funcArity = elemFunction.getArity();
			   
			   result = new XSInteger(String.valueOf(funcArity));
			}
			else {
			   NodeTest nodeTest = (NodeTest)m_arg0;
			   String funcNameRefStr = getFunctionNameRefStrValue(nodeTest);  
			   
			   throw new TransformerException("XPST0017 : An XSL function declaration for function reference " + funcNameRefStr 
					                                                                                           + " not found.", srcLocator); 
			}
		}
		else if (m_arg0 instanceof XSL3ConstructorOrExtensionFunction) {
			XSL3ConstructorOrExtensionFunction xsl3ConstructorOrExtensionFunction = (XSL3ConstructorOrExtensionFunction)m_arg0;
			
			XObject xObj = xsl3ConstructorOrExtensionFunction.execute(xctxt);
			
			if (xObj instanceof XPathNamedFunctionReference) {
				XPathNamedFunctionReference xpathNamedFunctionReference = (XPathNamedFunctionReference)xObj;
				String localName = xpathNamedFunctionReference.getFuncLocalName();
				String fNamespace = xpathNamedFunctionReference.getFuncNamespace();
				
				Short arity = xpathNamedFunctionReference.getRuntimeArity();
				
				FunctionTable funcTable = xctxt.getFunctionTable();				
				
				Object funcId = null;

				if ((fNamespace == null) || ((XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(fNamespace))) { 
					funcId = funcTable.getFunctionIdForXSLBuiltinFunc(localName);
				}
				else if ((XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI).equals(fNamespace)) {    	       	   
					funcId = funcTable.getFunctionIdForXPathBuiltinMathFunc(localName);
				}
				else if ((XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI).equals(fNamespace)) {    	       	   
					funcId = funcTable.getFunctionIdForXPathBuiltinMapFunc(localName);
				}
				else if ((XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI).equals(fNamespace)) {     	   
					funcId = funcTable.getFunctionIdForXPathBuiltinArrayFunc(localName);
				}				
				
				if (funcId != null) {					
					Function function = funcTable.getFunction(Integer.valueOf(funcId.toString()));					
					List<Short> funcDefinedArity = Arrays.asList(function.getArity());
					
					if (funcDefinedArity.contains(arity)) {
						result = new XSInteger(String.valueOf(arity));
					}
					else {
						throw new TransformerException("XPST0017 : An XSL function declaration for function reference {" 
					                                                                                       + fNamespace + "}" + localName + "#" + arity + " not found.", srcLocator);	
					}
				}
			}
			else if (xObj instanceof XPathInlineFunction) {
				XPathInlineFunction xpathInlineFunction = (XPathInlineFunction)xObj;
				List<XPathInlineFunctionParameter> funcParamList = xpathInlineFunction.getFuncParamList();
				
				result = new XSInteger(String.valueOf(funcParamList.size()));
			}
		}
		else if (m_arg0 instanceof XPathInlineFunction) {
			XPathInlineFunction xpathInlineFunction = (XPathInlineFunction)m_arg0;
			List<XPathInlineFunctionParameter> funcParamList = xpathInlineFunction.getFuncParamList();
			
			result = new XSInteger(String.valueOf(funcParamList.size()));
		}
		
		if (result == null) {
		   throw new TransformerException("XPTY0004 : An XPath 3.1 function 'function-arity' first argument should be "
		   		                                                                            + "a function item, that should have "
		   		                                                                            + "declaration within an XSL stylesheet or within an XPath expression.", srcLocator);
		}
		
		return result;
	}
	
	/**
	 * Method definition, to get an XPath function's arity for named 
	 * function reference.
	 * 
	 * @param xpathNamedFunctionReference						An XPathNamedFunctionReference object
	 * @param xctxt												An XPath context object
	 * @return													An XPath function's arity value
	 * @throws TransformerException
	 */
	private XObject getFunctionArityXPathNamedFuncReference(XPathNamedFunctionReference xpathNamedFunctionReference, 
			                                                                                               XPathContext xctxt) throws TransformerException {
		XObject result = null;
		
		SourceLocator srcLocator = xctxt.getSAXLocator();
		
		/**
		 * This is an XPath function's arity value, computed mainly during
		 * XPath parse of function expression specified within an XSL
		 * stylesheet or an XPath literal expression. This arity value is
		 * verified below with an XPath function's arity value defined within 
		 * XPath 3.1 F&O spec and correspondingly configured within Xalan-J code.
		 */
		Short runTimeArity = xpathNamedFunctionReference.getRuntimeArity();
		
		int fnConcatRunTimeArity = 0;
		
		String funcName = xpathNamedFunctionReference.getFuncLocalName();
		String funcNamespace = xpathNamedFunctionReference.getFuncNamespace();
		
		if ((XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(funcNamespace) && (Keywords.FUNC_CONCAT_STRING).equals(funcName)) {
			if (runTimeArity == null) {
			   fnConcatRunTimeArity = xpathNamedFunctionReference.getFnConcatRuntimeArity(); 
			}
		}
		
		short funcActualArity = FUNC_ARITY_NOT_KNOWN;				
		
		String funcNameRefStr = null;
		
		if (fnConcatRunTimeArity == 0) {
		   funcNameRefStr = "{" + funcNamespace + "}" + funcName + "#" + runTimeArity;
		}
		else {
		   funcNameRefStr = "{" + funcNamespace + "}" + funcName + "#" + fnConcatRunTimeArity;
		}
		
		ElemFunction elemFunction = xpathNamedFunctionReference.getXslStylesheetFunction();
		
		if ((XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(funcNamespace) || (XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI).equals(funcNamespace) ||
						                                                               (XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI).equals(funcNamespace) || 
						                                                               (XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI).equals(funcNamespace) ||
						                                                               (XMLConstants.W3C_XML_SCHEMA_NS_URI).equals(funcNamespace)) {				   
			XSL3FunctionService xsl3FunctionService = XSLFunctionBuilder.getXSLFunctionService();
			Function function = xsl3FunctionService.getXPathBuiltInFunction(funcName, funcNamespace, xctxt);
			
			if ((function == null) && (XMLConstants.W3C_XML_SCHEMA_NS_URI).equals(funcNamespace)) {
				if (xsl3FunctionService.isXmlSchemaBuiltInAtomicTypeName(funcName)) {  
				   funcActualArity = 1;
				   result = new XSInteger(String.valueOf(funcActualArity));
				}
			}
			else if (function instanceof FuncConcat) {
				FuncConcat funcConcat = (FuncConcat)function;
				int funcMinArity = funcConcat.getMinArity();
				int funcMaxArity = funcConcat.getMaxArity();
				
				if ((fnConcatRunTimeArity >= funcMinArity) && (fnConcatRunTimeArity <= funcMaxArity)) {
				   result = new XSInteger(String.valueOf(fnConcatRunTimeArity));
				}
				else {
				   throw new TransformerException("XPST0017 : An XSL function declaration for function reference " + funcNameRefStr 
							                                                                                       + " not found.", srcLocator);
				}
			}
			else {
				Short[] funcDefinedArityArr = function.getArity();	
				
				List<Short> funcDefinedArityList = Arrays.asList(funcDefinedArityArr);
				
				if (funcDefinedArityList.contains(runTimeArity)) {
					funcActualArity = runTimeArity;
					result = new XSInteger(String.valueOf(funcActualArity));
				}
				else {					 
					throw new TransformerException("XPST0017 : An XSL function declaration for function reference " + funcNameRefStr 
																												    + " not found.", srcLocator); 
				}
			}
			
		}
		else if (elemFunction != null) {
			result = new XSInteger("" + elemFunction.getArity()); 
		}
		
		if (result == null) {
			throw new TransformerException("XPST0017 : An XSL function declaration for function reference " + funcNameRefStr 
					   																					    + " not found.", srcLocator);
		}
		
		return result;
	}
	
	/**
	 * Method definition, to get a string value representing name 
	 * of an XPath NodeTest object reference.  
	 * 
	 * @param nodeTest					An XPath NodeTest object reference
	 * @return							String value representing name of
	 *                                  an XPath NodeTest object reference.	
	 */
	private String getFunctionNameRefStrValue(NodeTest nodeTest) {
		
		String result = null;
		
		String localName = nodeTest.getLocalName();
		String nsUri = nodeTest.getNamespace();
		
		int hashCharIdx = localName.indexOf('#');
		
		QName qName = null;
		
		if (hashCharIdx != -1) {
			qName = new QName(nsUri, localName.substring(0, hashCharIdx));
		}
		else {
			qName = new QName(nsUri, localName); 
		}
		
		int arity = FUNC_ARITY_NOT_KNOWN;
		
		if (hashCharIdx != -1) {
			arity = Integer.valueOf(localName.substring(hashCharIdx + 1));
		}
		
		result = qName.toString() + ((arity != FUNC_ARITY_NOT_KNOWN) ? ("#" + arity) : "");
		
		return result;
	}
}
