/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.xpath.functions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Vector;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.extensions.ExpressionContext;
import org.apache.xalan.templates.Constants;
import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.templates.XMLNSDecl;
import org.apache.xalan.transformer.TransformerImpl;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xerces.impl.dv.InvalidDatatypeValueException;
import org.apache.xerces.impl.dv.xs.XSSimpleTypeDecl;
import org.apache.xml.utils.QName;
import org.apache.xpath.Expression;
import org.apache.xpath.ExpressionNode;
import org.apache.xpath.ExpressionOwner;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathVisitor;
import org.apache.xpath.compiler.Keywords;
import org.apache.xpath.composite.XPath3NamedFunctionReference;
import org.apache.xpath.composite.XPathSequenceConstructor;
import org.apache.xpath.composite.XPathSequenceType;
import org.apache.xpath.functions.string.FuncConcat;
import org.apache.xpath.objects.XPath3FunctionItem;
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
import org.apache.xpath.operations.CastableAs;

import xml.xpath31.processor.types.XSAnyAtomicType;
import xml.xpath31.processor.types.XSString;

/**
 * Class definition, to implement an XPath 3.1 dynamic function call, 
 * and xdm map & array information lookup using function call syntax 
 * and unary lookup syntax, respectively.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XPathDynamicFunctionCall extends Expression {
    
    private static final long serialVersionUID = -4177034386870890029L;

    /**
     * There are following three types of XPath expression evaluations, that 
     * this class implementation solves:
     * 
     * $funcVar(arg1, ...)   This is a call to an xdm inline function definition, 
     *                       where variable $funcVar is a function item.
     *                                
     * $mapVar(key)          This is an xdm map entry's value lookup via function 
     *                       call syntax.         
     * 
     * $mapVar?key           This is an xdm map entry's value lookup via unary 
     *                       lookup operator.
     *                  
     * $arrayVar?index       This is an xdm array item lookup for a given array 
     *                       variable reference and index value, for e.g $arrayVar?3.                  
     */
    
    private String m_funcRefVarName;
    
    private boolean m_isUnaryLookup;
    
    private List<String> m_argList;
    
    private List<String> m_trailingArgList;
    
    private String[] m_xpathChainedArgListArr;
    
    /**
     * Function argument run-time value, that is first operand of
     * XPath operator "=>" whose right operand is this dfc compiled
     * object.
     */
    private XObject m_ArrowOpArgObj;    
    
    // Class field, used for Xalan-J fixupVariables action
    private Vector m_vars;
    
    // Class field, used for Xalan-J fixupVariables action
    private int m_globals_size;
    
    private XSL3FunctionService m_xsl3FunctionService = XSLFunctionBuilder.getXSLFunctionService();
    
    /**
	 * Evaluate an XPath 3.1 dynamic function call. The function must 
	 * return a valid object.
	 * 
	 * @param xctxt                        An XPath context object
	 * @return                             A valid XObject
	 *
	 * @throws javax.xml.transform.TransformerException
	 */
    public XObject execute(XPathContext xctxt) throws TransformerException {
        
       XObject evalResult = null;
       
       SourceLocator srcLocator = xctxt.getSAXLocator();
       
       int contextNode = xctxt.getContextNode();
       
       Map<QName, XObject> xpathVariableMap = xctxt.getXPathVarMap();
                    
       // Try find an XPath function reference object
       XObject functionRef = xpathVariableMap.get(new QName(m_funcRefVarName));
       
       try {
    	   if (functionRef == null) {
    		   ExpressionContext exprContext = xctxt.getExpressionContext();

    		   try {
    			   functionRef = exprContext.getVariableOrParam(new QName(m_funcRefVarName));
    		   }
    		   catch (TransformerException ex) {
    			   // Trying to get an XPath inline function reference, from within 
    			   // stylesheet's global variable scope. 

    			   ExpressionNode expressionNode = getExpressionOwner();
    			   ExpressionNode stylesheetRootNode = null;

    			   while (expressionNode != null) {
    				   stylesheetRootNode = expressionNode;
    				   expressionNode = expressionNode.exprGetParent();                     
    			   }

    			   StylesheetRoot stylesheetRoot = (StylesheetRoot)stylesheetRootNode;
    			   Map<QName, XPathInlineFunction> globalInlineFunctionVarMap = stylesheetRoot.getInlineFunctionVarMap();
    			   functionRef = globalInlineFunctionVarMap.get(new QName(m_funcRefVarName));

    			   String errMesg = ex.getMessage();

    			   if (errMesg.startsWith("XPST0008")) {
    				   throw ex; 
    			   }
    		   }           
    	   }

    	   List<XMLNSDecl> prefixTable = null;

    	   if (functionRef != null) {
    		   prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);

    		   if (functionRef instanceof XPathInlineFunction) {
    			   if (m_argList == null) {
    				   m_argList = new ArrayList<String>(); 
    			   }

    			   XPathInlineFunction xpathInlineFunc = (XPathInlineFunction)functionRef;

    			   evalResult = m_xsl3FunctionService.evaluateXPathInlineFunction(xpathInlineFunc, m_argList, m_ArrowOpArgObj, 
																					    					   xctxt, prefixTable, m_vars, m_globals_size, 
																					    					   m_xpathVarList, m_funcRefVarName);               

    			   if ((evalResult instanceof XPathInlineFunction) && (m_trailingArgList != null)) {
    				   Map<QName,XObject> xpathVarMap = xctxt.getXPathVarMap();

    				   List<XPathInlineFunctionParameter> xpathInlineFuncParamList = xpathInlineFunc.getFuncParamList();	                

    				   try {
    					   if ((m_argList != null) && (xpathInlineFuncParamList.size() == m_argList.size())) {
    						   int size1 = xpathInlineFuncParamList.size();

    						   for (int idx = 0; idx < size1; idx++) {
    							   XPathInlineFunctionParameter inlineFuncParam = xpathInlineFuncParamList.get(idx);
    							   String funcParamName = inlineFuncParam.getParamName();
    							   XPathSequenceType xpathSeqType = inlineFuncParam.getParamType();

    							   String xpathArgStr = m_argList.get(idx);

    							   XPath argXPath = new XPath(xpathArgStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

    							   if (m_vars != null) {
    								   argXPath.fixupVariables(m_vars, m_globals_size);
    							   }

    							   XObject xObj = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());

    							   if (xpathSeqType != null) {
    								   CastableAs castableAs = new CastableAs();
    								   castableAs.setLeftRight(xObj, xpathSeqType);

    								   XObject xObj2 = castableAs.execute(xctxt);

    								   if (!xObj2.bool()) {
    									   throw new TransformerException("XPTY0004 : An XPath 3.1 inline function parameter '" + funcParamName + "' argument "
																			    											    + "value doesn't match an sequence "
																			    											    + "expected type.", srcLocator);
    								   }
    							   }

    							   xpathVarMap.put(new QName(funcParamName), xObj);
    						   }
    					   }
    					   else {
    						   throw new TransformerException("XPTY0004 : An XPath 3.1 inline function argument list size is not equals to parameter list size.", srcLocator); 
    					   }

    					   if (m_trailingArgList.size() == 1) {
    						   String xpathStr1 = m_trailingArgList.get(0);

    						   if ("".equals(xpathStr1)) {
    							   m_trailingArgList = new ArrayList<String>(); 
    						   }
    					   }

    					   evalResult = m_xsl3FunctionService.evaluateXPathInlineFunction((XPathInlineFunction)evalResult, m_trailingArgList, null, 
    							   xctxt, prefixTable, m_vars, m_globals_size, 
    							   m_xpathVarList, m_funcRefVarName);
    				   }
    				   finally {
    					   int size1 = xpathInlineFuncParamList.size();

    					   for (int idx = 0; idx < size1; idx++) {
    						   XPathInlineFunctionParameter inlineFuncParam = xpathInlineFuncParamList.get(idx);
    						   String funcParamName = inlineFuncParam.getParamName();

    						   xpathVarMap.remove(new QName(funcParamName));
    					   }
    				   }
    			   }
    			   else if ((evalResult instanceof XPath3NamedFunctionReference) && (m_trailingArgList != null)) {
    				   evalResult = m_xsl3FunctionService.evaluateXPathNamedFunctionReference((XPath3NamedFunctionReference)evalResult, m_trailingArgList, 
    						   null, prefixTable, m_vars, m_globals_size, getExpressionOwner(), 
    						   xctxt); 
    			   }
    		   }
    		   else if (functionRef instanceof XPathMap) {
    			   evalResult = getDfcResultFromXdmMap((XPathMap)functionRef, xctxt, srcLocator, contextNode, prefixTable);
    		   }
    		   else if (functionRef instanceof XPathArray) {
    			   evalResult = getDfcResultFromXdmArray((XPathArray)functionRef, xctxt, srcLocator, contextNode, prefixTable);
    		   }
    		   else if (functionRef instanceof XPath3FunctionItem) {
    			   evalResult = getDfcResultFromXslFunction((XPath3FunctionItem)functionRef, xctxt, srcLocator, contextNode, prefixTable);
    		   }
    		   else if (functionRef instanceof XPath3NamedFunctionReference) {
    			   evalResult = getDfcResultFromNamedFuncRef((XPath3NamedFunctionReference)functionRef, xctxt, srcLocator, contextNode, prefixTable);
    		   }
    		   else {
    			   Object funcRefObj1 = functionRef.object();

    			   if (funcRefObj1 instanceof Function) {
    				   evalResult = getDfcResultFromXPathBuiltInFunction((Function)funcRefObj1, xctxt, srcLocator, contextNode, prefixTable);
    			   }
    			   else if (funcRefObj1 instanceof ElemFunction) {    	    	   
    				   evalResult = getDfcResultFromXslFunctionDecl(functionRef, (ElemFunction)funcRefObj1, xctxt, srcLocator, contextNode, prefixTable);
    			   }
    			   else if (isFunctionRefXsSimpleTypeDefinition(functionRef)) {
    				   evalResult = getDfcResultFromSchemaSimpleTypeRef(functionRef, xctxt, srcLocator, contextNode, prefixTable);
    			   }
    			   else {
    				   throw new TransformerException("XPTY0004 : Variable '" + m_funcRefVarName + "' used to invoke an XPath dynamic "
																					    						             + "function call, refers to neither a "
																					    						             + "function, map or array.", srcLocator); 
    			   }
    		   }
    	   }
    	   else {
    		   throw new TransformerException("XPST0008 : Variable '" + m_funcRefVarName + "' has not been declared, or its declaration "
    				   																	                                                + "is not in scope.", srcLocator);    
    	   }

    	   if ((evalResult instanceof XPathInlineFunction) && (m_trailingArgList != null)) {
    		   evalResult = m_xsl3FunctionService.evaluateXPathInlineFunction((XPathInlineFunction)evalResult, m_trailingArgList, null, 
    				   xctxt, prefixTable, m_vars, m_globals_size, 
    				   m_xpathVarList, m_funcRefVarName); 
    	   }
      }
      catch (TransformerException ex) {
    	 throw ex; 
      }
      
      return evalResult;
      
    }

	@Override
    public void fixupVariables(Vector vars, int globalsSize) {
        m_vars = (Vector)(vars.clone());
        m_globals_size = globalsSize; 
    }
    
    @Override
    public void callVisitors(ExpressionOwner owner, XPathVisitor visitor) {
        // no op
    }

    @Override
    public boolean deepEquals(Expression expr) {
        return false;
    }
    
	/**
	 * Method definition to get an xdm array item value at a specified index.
	 * 
	 * @param xpathArr							An xdm array object instance
	 * @param indexVal							An array index value
	 * @param xctxt							    An XPath context object
	 * @return									An xdm value retrieved from the specified array index
	 * @throws TransformerException
	 */
    private XObject getXPathArrayResultByIndex(XPathArray xpathArr, XObject indexVal, XPathContext xctxt) 
    		                                                                                           throws TransformerException {
    	XObject evalResult;
    	
    	SourceLocator srcLocator = xctxt.getSAXLocator();
    	
    	String argValStr = XslTransformEvaluationHelper.getStrVal(indexVal);     				  

    	Integer intVal = null;     				  
    	
    	try {
    		intVal = Integer.valueOf(argValStr);
    		
    		if (!(intVal > 0 && (intVal <= xpathArr.size()))) {
	    			throw new TransformerException("XPTY0004 : Function call syntax for array information lookup, "
							    					                                                              + "needs to have one numeric argument with value greater or equal to one "
							    					                                                              + "specifying an index value for an array.", srcLocator); 
    		}
    	}
    	catch (NumberFormatException ex) {
    		throw new TransformerException("XPTY0004 : Function call syntax for array information lookup, "
								    				                                                      + "needs to have one numeric argument with value greater or equal to one "
								    				                                                      + "specifying an index value for an array.", srcLocator); 
    	}

    	evalResult = xpathArr.get(intVal - 1);
    	
    	return evalResult;
	}
    
    /**
     * Method definition, to lookup an xdm map entry's value for the specified key.
     * 
     * @param xpathMap								An xdm map object instance
     * @param xpathKeyStr							An XPath expression string for map's key
     * @param prefixTable							List of values from XSL transformation prefix
     *                                              table.
     * @param xctxt                                 An XPath context object
     * @return										Map entry's value for the supplied key	
     * @throws TransformerException
     */
    private XObject getXPathMapEntryValueByKey(XPathMap xpathMap, String xpathKeyStr, 
    									       List<XMLNSDecl> prefixTable, XPathContext xctxt) throws TransformerException {

    	XObject evalResult = null;

    	SourceLocator srcLocator = xctxt.getSAXLocator(); 

    	final int contextNode = xctxt.getCurrentNode();

    	if (prefixTable != null) {
    		xpathKeyStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(xpathKeyStr, prefixTable);
    	}

    	XPath argXPath = new XPath(xpathKeyStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
    	
    	if (m_vars != null) {
    		argXPath.fixupVariables(m_vars, m_globals_size);
    	}

    	XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());
    	
    	if ((argValue instanceof XString) || (argValue instanceof XNumber) || (argValue instanceof XBoolean) || (argValue instanceof XBooleanStatic)) {
    		evalResult = xpathMap.get(argValue);     					 
    		
    		if (evalResult == null) {
    			throw new TransformerException("XPTY0004 : An xdm map doesn't have an entry with key name '" + 
																									         XslTransformEvaluationHelper.getStrVal(argValue) + "'.",  
																									    	 srcLocator); 
    		}
    	}
    	else if (argValue instanceof XSAnyAtomicType) {
    		evalResult = xpathMap.get(argValue);     					 
    		
    		if (evalResult == null) {
    			throw new TransformerException("XPTY0004 : An xdm map doesn't have an entry with key name '" + 
																									    	 XslTransformEvaluationHelper.getStrVal(argValue) + "'.",  
																									    	 srcLocator); 
    		} 
    	}   	
    	else if (argValue instanceof ResultSequence) {
    		ResultSequence argSeq = (ResultSequence)argValue;
    		ResultSequence evalResultSeq = new ResultSequence();
    		
    		int argSeqLength = argSeq.size();
    		
    		for (int idx = 0; idx < argSeqLength; idx++) {
    			XObject argSeqItem = argSeq.item(idx);
    			evalResultSeq.add(xpathMap.get(argSeqItem));
    		}

    		evalResult = evalResultSeq;
    	}
    	else if (argValue instanceof XMLNodeCursorImpl) {    	        		
    		if (m_isUnaryLookup) {
    			evalResult = xpathMap.get(new XSString(xpathKeyStr));
    		}
    		else {
    			ResultSequence argSeq = XslTransformEvaluationHelper.getResultSequenceFromXObject(argValue, xctxt);
        	    ResultSequence evalResultSeq = new ResultSequence();
        	    
        	    int argSeqLength = argSeq.size();
        		
        	    for (int idx = 0; idx < argSeqLength; idx++) {
        			XObject argSeqItem = argSeq.item(idx);
        			String strValue = XslTransformEvaluationHelper.getStrVal(argSeqItem);
        			evalResultSeq.add(xpathMap.get(new XSString(strValue)));
        		}

        		if (evalResultSeq.size() == 1) {
        		   evalResult = evalResultSeq.item(0);
        		}
        		else {
        		   evalResult = evalResultSeq;
        		}
    		}
    	}
    	else {
    		throw new TransformerException("XPTY0004 : An xdm map doesn't have an entry with the specified key value.", srcLocator); 
    	}

    	return evalResult;		  
    }
    
    /**
     * Method definition to check whether, an XPath dynamic function call
     * resolves to an XPath simple type constructor function call.
     */
    private boolean isFunctionRefXsSimpleTypeDefinition(XObject functionRef) {
		
    	boolean result = false;
		
		if ((functionRef instanceof ResultSequence) && (((ResultSequence)functionRef).size() == 1)) {
			XObject xObj = (((ResultSequence)functionRef)).item(0);
			
			if (xObj instanceof XSString) {
			   XSString xsString = (XSString)xObj;
			   
			   if ((Expression.XS_SIMPLE_TYPE_NAME).equals(xsString.stringValue()) && (xsString.getXsTypeDefinition() != null)) {
				   result = true; 
			   }
			}
		}
		
		return result;
	}
    
    public String getFuncRefVarName() {
        return m_funcRefVarName;
    }

    public void setFuncRefVarName(String funcRefVarName) {
        this.m_funcRefVarName = funcRefVarName;
    }

    public List<String> getArgList() {
        return m_argList;
    }

    public void setArgList(List<String> argList) {
        this.m_argList = argList;
    }
    
    public void setIsFromUnaryLookupEvaluation(boolean isUnaryLookup) {
		m_isUnaryLookup = isUnaryLookup; 		
	}
	
	public boolean getIsFromUnaryLookupEvaluation() {
		return m_isUnaryLookup;
	}

	public void setTrailingArgList(List<String> strList) {
		m_trailingArgList = strList; 		
	}
	
	public List<String> getTrailingArgList() {
		return m_trailingArgList;
	}
	
	public void setChainedArgXPathStrArray(String[] strArray) {	
		m_xpathChainedArgListArr = strArray; 
	}
	
	public String[] getChainedArgXPathStrArray() {
		return m_xpathChainedArgListArr;
	}

	public XObject getArg0() {
		return m_ArrowOpArgObj;
	}
	
	public void setArg0(XObject lArgObj) {
		m_ArrowOpArgObj = lArgObj; 		
	}
	
	/**
	 * Method definition, to get XPath 3.1 dynamic function call syntax result,
	 * that gets result from the supplied xdm map, using function call syntax 
	 * within the originating XSL stylesheet.
	 * 
	 * @param xpathMap							An xdm map that is the source of result
	 *                                          value from this method.
	 * @param xctxt                             An XPath context object
	 * @param srcLocator                        An XSL transformation SourceLocator object
	 * @param contextNode                       An XPath context node handle
	 * @param prefixTable                       An XSL transformation namespace prefix table
	 * @return                                  The result of XPath expression evaluation
	 * @throws TransformerException
	 */
	private XObject getDfcResultFromXdmMap(XPathMap xpathMap, XPathContext xctxt, SourceLocator srcLocator,
			                               int contextNode, List<XMLNSDecl> prefixTable) throws TransformerException {
		
		XObject result = null;

		if (m_xpathChainedArgListArr != null) {
			int size1 = m_xpathChainedArgListArr.length;
			
			for (int idx = 0; idx < size1; idx++) {
				String argXPathStr = m_xpathChainedArgListArr[idx];     				 
				
				if (idx == 0) {
					result = getXPathMapEntryValueByKey(xpathMap, argXPathStr, prefixTable, xctxt);
				}
				else if (result instanceof XPathMap) {
					result = getXPathMapEntryValueByKey((XPathMap)result, argXPathStr, prefixTable, xctxt); 
				}
				else if (result instanceof XPathArray) {
					if (prefixTable != null) {
						argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
					}

					XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
					
					if (m_vars != null) {
						argXPath.fixupVariables(m_vars, m_globals_size);
					}

					XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());

					result = getXPathArrayResultByIndex((XPathArray)result, argValue, xctxt); 
				}
				else if (result instanceof XPathInlineFunction) {										
					if (prefixTable != null) {
						argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
					}

					XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
					
					if (m_vars != null) {
						argXPath.fixupVariables(m_vars, m_globals_size);
					}
					
					Expression expr1 = argXPath.getExpression();
					
					List<String> argList = new ArrayList<String>();
					
					if (expr1 instanceof XPathSequenceConstructor) {
					   XPathSequenceConstructor xpathSequenceConstructor = (XPathSequenceConstructor)expr1;
					   argList = xpathSequenceConstructor.getSequenceConstructorXPathParts();
					}
					else {
					   argList.add(argXPathStr);
					}
					
					result = m_xsl3FunctionService.evaluateXPathInlineFunction((XPathInlineFunction)result, argList, null, 
																							    	    			xctxt, prefixTable, m_vars, m_globals_size, 
																							    	    			m_xpathVarList, m_funcRefVarName);
				}
			}
		}
		else {
			if (m_argList != null) {
				if (m_argList.size() != 1) {
					throw new TransformerException("XPTY0004 : Function call reference for map information lookup, needs to have "
																															     + "one argument which should be one of map's key "
																															     + "name.", srcLocator); 
				}
				else {
					String argXPathStr = m_argList.get(0);
					
					if ("*".equals(argXPathStr)) {
						// This is xdm map's wild-card key specifier. To return 
						// all the map entry values as typed sequence.     				  
						
						Map<XObject, XObject> nativeMap = xpathMap.getNativeMap();
						
						ResultSequence rSeq = new ResultSequence();
						
						Set<XObject> keySet = nativeMap.keySet();
						
						Iterator<XObject> iter = keySet.iterator();
						
						while (iter.hasNext()) {
							XObject xObj = iter.next();
							rSeq.add(nativeMap.get(xObj));
						}

						result = rSeq;
					}
					else if (".".equals(argXPathStr)) {
						XObject contextItem = xctxt.getXPath3ContextItem();
						result = xpathMap.get(contextItem);
					}
					else {
						boolean isFnRandomNumGeneratorNextFuncCall = false;

						Map<XObject, XObject> nativeMap = xpathMap.getNativeMap();

						if ((nativeMap.size() == 3) && (Constants.FN_XALAN_RNG_NEXT + "()").equals(argXPathStr)) {
							XObject xObj1 = nativeMap.get(new XString(Constants.ELEMNAME_NUMBER_STRING)); 
							XObject xObj2 = nativeMap.get(new XString(Constants.FN_XALAN_RNG_NEXT));
							XObject xObj3 = nativeMap.get(new XString(Constants.FN_XALAN_RNG_PERMUTE_STR));
							
							if ((xObj1 != null) && (xObj2 != null) && (xObj3 != null)) {
								// An XPath expression is function call fn:random-number-generator's 
								// 'next' key. 
								
								isFnRandomNumGeneratorNextFuncCall = true;
							}
						}

						if (!isFnRandomNumGeneratorNextFuncCall) {							
							String[] xpathExprPartArray = argXPathStr.split("\\s+"); 
							
							if (xpathExprPartArray.length == 1) {
							    result = getXPathMapEntryValueByKey(xpathMap, argXPathStr, prefixTable, xctxt);
							}
							else if (xpathExprPartArray.length == 3) {
							    // Evaluate, an XPath 3.1 map information lookup expression, like $map?5 eq 2
								
								result = getXPathMapEntryValueByKey(xpathMap, xpathExprPartArray[0], prefixTable, xctxt);

                                String str1 = null;
								
								if ((result instanceof XSString) || (result instanceof XString)) {
								   str1 = "'" + XslTransformEvaluationHelper.getStrVal(result) + "'"; 
								}
								else {
								   str1 = XslTransformEvaluationHelper.getStrVal(result); 
								}

								String xpathExprStr = str1 + " " + xpathExprPartArray[1] + " " + xpathExprPartArray[2];

								XPath xpathObj = new XPath(xpathExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

								if (m_vars != null) {
									xpathObj.fixupVariables(m_vars, m_globals_size);
								}

								result = xpathObj.execute(xctxt, contextNode, xctxt.getNamespaceContext());  
							}
							else {
								// Evaluate, an XPath 3.1 map information lookup expression, like $map?(3.0) eq 'abc'
								
								StringBuffer strBuff = new StringBuffer();
								
								for (int idx = 0; idx < xpathExprPartArray.length - 2; idx++) {
								   strBuff.append(xpathExprPartArray[idx] + " ");
								}
								
								String xpathExprStr = (strBuff.toString()).trim();
								
								result = getXPathMapEntryValueByKey(xpathMap, xpathExprStr, prefixTable, xctxt);
								
								String str1 = null;
								
								if ((result instanceof XSString) || (result instanceof XString)) {
								   str1 = "'" + XslTransformEvaluationHelper.getStrVal(result) + "'"; 
								}
								else {
								   str1 = XslTransformEvaluationHelper.getStrVal(result); 
								}
								
								xpathExprStr = str1 + " " + xpathExprPartArray[xpathExprPartArray.length - 2] + " " 
								                                                                              + xpathExprPartArray[xpathExprPartArray.length - 1];
								
								XPath xpathObj = new XPath(xpathExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

								if (m_vars != null) {
									xpathObj.fixupVariables(m_vars, m_globals_size);
								}

								result = xpathObj.execute(xctxt, contextNode, xctxt.getNamespaceContext());
							}

							if ((result instanceof XPathMap) && (m_trailingArgList != null)) {
								if (m_trailingArgList.size() == 1) {
									argXPathStr = m_trailingArgList.get(0); 
									
									result = getXPathMapEntryValueByKey((XPathMap)result, argXPathStr, prefixTable, xctxt);
								}
								else {
									// Return an empty sequence
									
									result = new ResultSequence(); 
								}
							}
							else if ((result instanceof XPathInlineFunction) && (m_trailingArgList != null)) {
								result = m_xsl3FunctionService.evaluateXPathInlineFunction((XPathInlineFunction)result, m_trailingArgList, null, 
																																		  xctxt, prefixTable, m_vars, m_globals_size, 
																																		  m_xpathVarList, m_funcRefVarName);
							}
						}
						else {
							XPath xpathObj = new XPath(Keywords.FUNC_RANDOM_NUMBER_GENERATOR + "()", srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

							if (m_vars != null) {
								xpathObj.fixupVariables(m_vars, m_globals_size);
							}

							result = xpathObj.execute(xctxt, contextNode, xctxt.getNamespaceContext());
						}
					}
				}
			}
			else if (m_ArrowOpArgObj != null) {
				Map<XObject, XObject> nativeMap = xpathMap.getNativeMap();

				result = nativeMap.get(m_ArrowOpArgObj); 
			}
		}

		return result;		
	}
	
	/**
	 * Method definition, to get XPath 3.1 dynamic function call syntax result,
	 * that gets result from the supplied xdm array, using function call syntax 
	 * within the originating XSL stylesheet.
	 * 
	 * @param xpathArr							An xdm array that is the source of result
	 *                                          value from this method.
	 * @param xctxt                             An XPath context object
	 * @param srcLocator                        An XSL transformation SourceLocator object
	 * @param contextNode                       An XPath context node handle
	 * @param prefixTable                       An XSL transformation namespace prefix table
	 * @return                                  The result of XPath expression evaluation
	 * @throws TransformerException
	 */
	private XObject getDfcResultFromXdmArray(XPathArray xpathArr, XPathContext xctxt, SourceLocator srcLocator,
			                                 int contextNode, List<XMLNSDecl> prefixTable) throws TransformerException {
		
		XObject result = null;

		if (m_xpathChainedArgListArr != null) {
			int arrSize = m_xpathChainedArgListArr.length;
			
			for (int idx = 0; idx < arrSize; idx++) {
				String argXPathStr = m_xpathChainedArgListArr[idx];     				 
				
				if (idx == 0) {
					if (prefixTable != null) {
						argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
					}

					XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
					
					if (m_vars != null) {
						argXPath.fixupVariables(m_vars, m_globals_size);
					}

					XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());      					 
					
					result = getXPathArrayResultByIndex(xpathArr, argValue, xctxt);
				}
				else if (result instanceof XPathMap) {
					result = getXPathMapEntryValueByKey((XPathMap)result, argXPathStr, prefixTable, xctxt); 
				}
				else if (result instanceof XPathArray) {
					if (prefixTable != null) {
						argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
					}

					XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
					
					if (m_vars != null) {
						argXPath.fixupVariables(m_vars, m_globals_size);
					}

					XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());

					result = getXPathArrayResultByIndex((XPathArray)result, argValue, xctxt); 
				}
			}
		}
		else {
			if (m_argList != null) {
				if (m_argList.size() != 1) {
					throw new TransformerException("XPTY0004 : Function call syntax for array information lookup, needs to have "
																															    + "one argument which should be position "
																															    + "within an array.", srcLocator); 
				}
				else {
					String argXPathStr = m_argList.get(0);
					
					if ("*".equals(argXPathStr)) {
						// This is xdm array's wild-card key specifier. To return 
						// all the array values as typed sequence. 
						
						ResultSequence rSeq = new ResultSequence();
						int arrSize = xpathArr.size();
						
						for (int idx = 0; idx < arrSize; idx++) {
							rSeq.add(xpathArr.get(idx));
						} 
						
						result = rSeq;
					}
					else if (".".equals(argXPathStr)) {
						XObject contextItem = xctxt.getXPath3ContextItem();     				  
						result = getXPathArrayResultByIndex(xpathArr, contextItem, xctxt);
					}
					else {
						if (prefixTable != null) {
							argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
						}

						XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
						
						if (m_vars != null) {
							argXPath.fixupVariables(m_vars, m_globals_size);
						}

						XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());	                  
						
						if (argValue instanceof ResultSequence) {
							ResultSequence rSeqArg = (ResultSequence)argValue;
							ResultSequence rSeqAnswer = new ResultSequence();
							
							int arrSize = rSeqArg.size();
							
							for (int idx = 0; idx < arrSize; idx++) {
								XObject oneArgValue = rSeqArg.item(idx);
								String strVal = XslTransformEvaluationHelper.getStrVal(oneArgValue);
								int arrQueryIndex = Integer.valueOf(strVal); 
								rSeqAnswer.add(xpathArr.get(arrQueryIndex - 1));
							}

							result = rSeqAnswer;
						}
						else {
							result = getXPathArrayResultByIndex(xpathArr, argValue, xctxt);
						}
					}
				}
			}
			else if (m_ArrowOpArgObj != null) {
				String str1 = XslTransformEvaluationHelper.getStrVal(m_ArrowOpArgObj);
				int i1 = Integer.valueOf(str1);
				result = xpathArr.get(i1 - 1); 
			}
		}

		return result;
	}		
	
	/**
	 * Method definition, to get XPath 3.1 dynamic function call syntax result,
	 * that gets result from the supplied function item (encapsulating xsl:function 
	 * compiled representation), using function call syntax within the originating XSL 
	 * stylesheet.
	 * 
	 * @param elemFuncItem					    An xdm function item object (encapsulating xsl:function 
	 *                                          compiled representation) that is the source of result
	 *                                          value from this method.
	 * @param xctxt                             An XPath context object
	 * @param srcLocator                        An XSL transformation SourceLocator object
	 * @param contextNode                       An XPath context node handle
	 * @param prefixTable                       An XSL transformation namespace prefix table
	 * @return                                  The result of XPath expression evaluation
	 * @throws TransformerException
	 */
	private XObject getDfcResultFromXslFunction(XPath3FunctionItem elemFuncItem, XPathContext xctxt, SourceLocator srcLocator,
			                                    int contextNode, List<XMLNSDecl> prefixTable) throws TransformerException {
		
		XObject result = null;

		ResultSequence argSequence = new ResultSequence();
		
		int argListSize = m_argList.size();
		
		for (int idx = 0; idx < argListSize; idx++) {
			String argXPathStr = m_argList.get(idx);
			
			if (prefixTable != null) {
				argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
			}

			XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
			
			if (m_vars != null) {
				argXPath.fixupVariables(m_vars, m_globals_size);
			}

			XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());
			argSequence.add(argValue);
		}

		ExpressionNode expressionNode = getExpressionOwner();
		ExpressionNode stylesheetRootNode = null;
		
		while (expressionNode != null) {
			stylesheetRootNode = expressionNode;
			expressionNode = expressionNode.exprGetParent();                     
		}
		
		ElemFunction elemFunction = null;
		TransformerImpl transformerImpl = null;
		
		if (stylesheetRootNode != null) {
			StylesheetRoot stylesheetRoot = (StylesheetRoot)stylesheetRootNode;
			transformerImpl = stylesheetRoot.getTransformerImpl();		
			elemFunction = elemFuncItem.getElemFunction();
		}

		if (elemFunction != null) {
		   result = elemFunction.evaluateXslFunction(transformerImpl, argSequence);
		}
		else {
		   Function function = elemFuncItem.getFunction();
		   
		   if (!function.isFuncArgPlaceholder()) {
			  result = function.execute(xctxt); 
		   }
		   else {
			  List<Expression> xpathFuncArgExprList = new ArrayList<Expression>();
			  
			  int size1 = argSequence.size();
			  int size2 = 0;
			  
			  if (function instanceof FunctionMultiArgs) {
				 FunctionMultiArgs funcMultiArgs = (FunctionMultiArgs)function;
				 
				 Expression arg0Expr = funcMultiArgs.getArg0();
				 Expression arg1Expr = funcMultiArgs.getArg1();
				 Expression arg2Expr = funcMultiArgs.getArg2();
				
				 Expression[] exprArr = funcMultiArgs.getArgs();
				 
				 if (arg0Expr instanceof FuncArgPlaceholder) {
					 size2++; 
				 }

				 if (arg1Expr instanceof FuncArgPlaceholder) {
					 size2++; 
				 }
				 
				 if (arg2Expr instanceof FuncArgPlaceholder) {
					 size2++; 
				 }
				 
				 if (arg0Expr != null) {
					 xpathFuncArgExprList.add(arg0Expr);
				 }

				 if (arg1Expr != null) {
					 xpathFuncArgExprList.add(arg1Expr);
				 }

				 if (arg2Expr != null) {
					 xpathFuncArgExprList.add(arg2Expr);
				 }
				 
				 if (exprArr != null) {
					for (int idx = 0; idx < exprArr.length; idx++) {
					   xpathFuncArgExprList.add(exprArr[idx]);
					   
					   if (exprArr[idx] instanceof FuncArgPlaceholder) {
						   size2++; 
					   }
					}
				 }
				 
				 if (size1 == size2) {
					int size3 = xpathFuncArgExprList.size();
					
					int argIdxAdded = 0;
					
					for (int idx = 0; idx < size3; idx++) {
					   Expression expr = xpathFuncArgExprList.get(idx);
					   
					   if (expr instanceof FuncArgPlaceholder) {
						   xpathFuncArgExprList.set(idx, argSequence.item(argIdxAdded));
						   argIdxAdded++;
					   }
					}
					
					try {
						for (int idx = 0; idx < size3; idx++) {
							Expression expr = xpathFuncArgExprList.get(idx);

							if ((idx == 0) && (arg0Expr instanceof FuncArgPlaceholder)) {
								funcMultiArgs.setArg(expr, 0); 					   
							}
							else if ((idx == 1) && (arg1Expr instanceof FuncArgPlaceholder)) {
								funcMultiArgs.setArg(expr, 1);
							}
							else if ((idx == 2) && (arg2Expr instanceof FuncArgPlaceholder)) {
								funcMultiArgs.setArg(expr, 2);
							}
                            else if (idx > 2) {								
                            	funcMultiArgs.setArg(exprArr[idx - 3], idx);
							}														
						}
					}
					catch (WrongNumberArgsException ex) {
					   // No op	
					}
					
					result = function.execute(xctxt);
				 }
				 else {
					throw new TransformerException("XPTY0004 : An XPath 3.1 dynamic function call argument cardinality "
							                                                                                           + "error occured.", srcLocator); 
				 }
			  }
			  else if (function instanceof Function3Args) {
				  Function3Args func3Args = (Function3Args)function;

				  Expression arg0Expr = func3Args.getArg0();
				  Expression arg1Expr = func3Args.getArg1();
				  Expression arg2Expr = func3Args.getArg2();

				  if (arg0Expr instanceof FuncArgPlaceholder) {
					  size2++; 
				  }

				  if (arg1Expr instanceof FuncArgPlaceholder) {
					  size2++; 
				  }

				  if (arg2Expr instanceof FuncArgPlaceholder) {
					  size2++; 
				  }

				  if (arg0Expr != null) {
					  xpathFuncArgExprList.add(arg0Expr);
				  }

				  if (arg1Expr != null) {
					  xpathFuncArgExprList.add(arg1Expr);
				  }

				  if (arg2Expr != null) {
					  xpathFuncArgExprList.add(arg2Expr);
				  }

				  if (size1 == size2) {
					  int size3 = xpathFuncArgExprList.size();

					  int argIdxAdded = 0;

					  for (int idx = 0; idx < size3; idx++) {
						  Expression expr = xpathFuncArgExprList.get(idx);

						  if (expr instanceof FuncArgPlaceholder) {
							  xpathFuncArgExprList.set(idx, argSequence.item(argIdxAdded));
							  argIdxAdded++;
						  }
					  }

					  try {
						  for (int idx = 0; idx < size3; idx++) {
							  Expression expr = xpathFuncArgExprList.get(idx);

							  if ((idx == 0) && (arg0Expr instanceof FuncArgPlaceholder)) {
								  func3Args.setArg(expr, 0); 					   
							  }
							  else if ((idx == 1) && (arg1Expr instanceof FuncArgPlaceholder)) {
								  func3Args.setArg(expr, 1);
							  }
							  else if ((idx == 2) && (arg2Expr instanceof FuncArgPlaceholder)) {
								  func3Args.setArg(expr, 2);
							  }									
						  }
					  }
					  catch (WrongNumberArgsException ex) {
						  // No op	
					  }

					  result = function.execute(xctxt);
				  }
				  else {
					  throw new TransformerException("XPTY0004 : An XPath 3.1 dynamic function call argument cardinality "
					  		                                                                                             + "error occured.", srcLocator); 
				  }
			  }
			  else if (function instanceof Function2Args) {
				  Function2Args func2Args = (Function2Args)function;

				  Expression arg0Expr = func2Args.getArg0();
				  Expression arg1Expr = func2Args.getArg1();

				  if (arg0Expr instanceof FuncArgPlaceholder) {
					  size2++; 
				  }

				  if (arg1Expr instanceof FuncArgPlaceholder) {
					  size2++; 
				  }

				  if (arg0Expr != null) {
					  xpathFuncArgExprList.add(arg0Expr);
				  }

				  if (arg1Expr != null) {
					  xpathFuncArgExprList.add(arg1Expr);
				  }

				  if (size1 == size2) {
					  int size3 = xpathFuncArgExprList.size();

					  int argIdxAdded = 0;

					  for (int idx = 0; idx < size3; idx++) {
						  Expression expr = xpathFuncArgExprList.get(idx);

						  if (expr instanceof FuncArgPlaceholder) {
							  xpathFuncArgExprList.set(idx, argSequence.item(argIdxAdded));
							  argIdxAdded++;
						  }
					  }

					  try {
						  for (int idx = 0; idx < size3; idx++) {
							  Expression expr = xpathFuncArgExprList.get(idx);

							  if ((idx == 0) && (arg0Expr instanceof FuncArgPlaceholder)) {
								  func2Args.setArg(expr, 0); 					   
							  }
							  else if ((idx == 1) && (arg1Expr instanceof FuncArgPlaceholder)) {
								  func2Args.setArg(expr, 1);
							  }							  								
						  }
					  }
					  catch (WrongNumberArgsException ex) {
						  // No op	
					  }

					  result = function.execute(xctxt);
				  }
				  else {
					  throw new TransformerException("XPTY0004 : An XPath 3.1 dynamic function call argument cardinality "
					  		                                                                                             + "error occured.", srcLocator); 
				  }
			  }
			  else if (function instanceof FunctionOneArg) {
				  FunctionOneArg funcOneArg = (FunctionOneArg)function;

				  Expression arg0Expr = funcOneArg.getArg0();

				  if (arg0Expr instanceof FuncArgPlaceholder) {
					  size2++; 
				  }

				  if (arg0Expr != null) {
					  xpathFuncArgExprList.add(arg0Expr);
				  }

				  if (size1 == size2) {
					  int size3 = xpathFuncArgExprList.size();

					  int argIdxAdded = 0;

					  for (int idx = 0; idx < size3; idx++) {
						  Expression expr = xpathFuncArgExprList.get(idx);

						  if (expr instanceof FuncArgPlaceholder) {
							  xpathFuncArgExprList.set(idx, argSequence.item(argIdxAdded));
							  argIdxAdded++;
						  }
					  }

					  try {
						  for (int idx = 0; idx < size3; idx++) {
							  Expression expr = xpathFuncArgExprList.get(idx);

							  if ((idx == 0) && (arg0Expr instanceof FuncArgPlaceholder)) {
								  funcOneArg.setArg(expr, 0); 					   
							  }							  							  							
						  }
					  }
					  catch (WrongNumberArgsException ex) {
						  // No op	
					  }

					  result = function.execute(xctxt);
				  }
				  else {
					  throw new TransformerException("XPTY0004 : An XPath 3.1 dynamic function call argument cardinality "
					  		                                                                                             + "error occured.", srcLocator); 
				  }
			  }
		   }
		}
		
		return result;
	}
	
	/**
	 * Method definition, to get XPath 3.1 dynamic function call syntax result,
	 * that gets result from the supplied xdm function reference object, using 
	 * function call syntax within the originating XSL stylesheet.
	 * 
	 * The XPath named function reference supplied as an argument to this method,
	 * may represent XPath built-in function, XSL function declaration (i.e, 
	 * representing xsl:function), XPath inline function declaration, or an 
	 * XML Schema constructor function call. 
	 * 
	 * @param functionRef					    An XPath function reference object
	 * @param xctxt                             An XPath context object
	 * @param srcLocator                        An XSL transformation SourceLocator object
	 * @param contextNode                       An XPath context node handle
	 * @param prefixTable                       An XSL transformation namespace prefix table
	 * @return                                  The result of XPath expression evaluation
	 * @throws TransformerException
	 */
	private XObject getDfcResultFromNamedFuncRef(XPath3NamedFunctionReference functionRef, XPathContext xctxt, SourceLocator srcLocator,
			                                     int contextNode, List<XMLNSDecl> prefixTable) throws TransformerException {
		
		XObject result = null;
		
		ElemFunction elemFunction = functionRef.getXslStylesheetFunction();
		
		if (elemFunction != null) {
			// Evaluate XSL stylesheet function call
			
			ResultSequence argSequence = new ResultSequence();
			
			if (m_argList != null) {
				int argListSize = m_argList.size();

				for (int idx = 0; idx < argListSize; idx++) {
					String argXPathStr = m_argList.get(idx);

					if (prefixTable != null) {
						argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
					}

					XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

					if (m_vars != null) {
						argXPath.fixupVariables(m_vars, m_globals_size);
					}

					XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());

					argSequence.add(argValue);
				}
		    }

			ExpressionNode expressionNode = getExpressionOwner();
			ExpressionNode stylesheetRootNode = null;
			
			while (expressionNode != null) {
				stylesheetRootNode = expressionNode;
				expressionNode = expressionNode.exprGetParent();                     
			}
			
			StylesheetRoot stylesheetRoot = (StylesheetRoot)stylesheetRootNode;

			TransformerImpl transformerImpl = stylesheetRoot.getTransformerImpl();

			result = elemFunction.evaluateXslFunction(transformerImpl, argSequence);
		}
		else {
			ResultSequence argSeq = null;
			
			if ((m_argList == null) && (m_ArrowOpArgObj != null)) {
			   argSeq = new ResultSequence();
			   argSeq.add(m_ArrowOpArgObj);
			}
			
		    result = m_xsl3FunctionService.evaluateXPathNamedFunctionReference((XPath3NamedFunctionReference)functionRef, m_argList, 
											    		                                                                argSeq, prefixTable, m_vars, m_globals_size, getExpressionOwner(), 
																													    xctxt);
		}
		
		return result;
	}
	
	/**
	 * Method definition, to get XPath 3.1 dynamic function call syntax result,
	 * that gets result from the supplied XPath built-in function compiled object, 
	 * using function call syntax within the originating XSL stylesheet.
	 * 
	 * @param funcObj					        An XPath built-in function object reference
	 * @param xctxt                             An XPath context object
	 * @param srcLocator                        An XSL transformation SourceLocator object
	 * @param contextNode                       An XPath context node handle
	 * @param prefixTable                       An XSL transformation namespace prefix table
	 * @return                                  The result of XPath expression evaluation
	 * @throws TransformerException
	 */
	private XObject getDfcResultFromXPathBuiltInFunction(Function funcObj, XPathContext xctxt, SourceLocator srcLocator, 
			                                             int contextNode, List<XMLNSDecl> prefixTable) throws TransformerException {
		
		XObject result = null;

		String funcNamespace = funcObj.getNamespace();
		String funcLocalName = funcObj.getLocalName();

		String requiredArityStr = "";
		String expandedFuncName = null;
		boolean isRuntimeArityOk = false;
		
		if (funcObj instanceof FuncConcat) {
			FuncConcat funcConcat = (FuncConcat)funcObj;
			int concatRunTimeArityValue = m_argList.size();
			expandedFuncName = "{" + funcNamespace + ":" + funcLocalName + "}#" + concatRunTimeArityValue;
			int minArity = funcConcat.getMinArity();
			int maxArity = funcConcat.getMaxArity();
			requiredArityStr = (minArity + " .. " + maxArity); 
			
			if ((concatRunTimeArityValue >= minArity) && (concatRunTimeArityValue <= maxArity)) {
				isRuntimeArityOk = true; 
			}
		}
		else {
			short runTimeArityValue = 0;
			
			if (m_argList != null) {
				runTimeArityValue = (short)(m_argList.size());
				
				if (m_ArrowOpArgObj != null) {
					runTimeArityValue++;
				}
			}
			else if (m_ArrowOpArgObj != null) {
				runTimeArityValue++;
			}
			
			expandedFuncName = "{" + funcNamespace + ":" + funcLocalName + "}#" + runTimeArityValue;
			Short[] funcDefinedArity = funcObj.getArity();
			List<Short> arityList = Arrays.asList(funcDefinedArity);
			int listSize1 = arityList.size();
			StringBuffer strBuff = new StringBuffer();
			
			for (int idx = 0; idx < listSize1; idx++) {
				String str1 = String.valueOf(arityList.get(idx));
				
				if (idx < (listSize1 - 1)) {
					strBuff.append(str1 + ",");
				}
				else {
					strBuff.append(str1);
				}
			}

			requiredArityStr = strBuff.toString(); 

			if (arityList.contains(runTimeArityValue)) {
				isRuntimeArityOk = true; 
			}
		}

		int argListSize = 0;		
		
		if (m_argList != null) {
		   argListSize = m_argList.size();
		}

		if (isRuntimeArityOk) {    	    		 
			try {
				if (m_ArrowOpArgObj != null) {
					funcObj.setArg(m_ArrowOpArgObj, 0);
					
					for (int idx = 0; idx < argListSize; idx++) {
						String argXPathStr = m_argList.get(idx);
						
						if (prefixTable != null) {
							argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
						}

						XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
						
						if (m_vars != null) {
							argXPath.fixupVariables(m_vars, m_globals_size);
						}

						XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());
						funcObj.setArg(argValue, idx + 1);
					}
				}
				else {
					for (int idx = 0; idx < argListSize; idx++) {
						String argXPathStr = m_argList.get(idx);
						
						if (prefixTable != null) {
							argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
						}

						XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
						
						if (m_vars != null) {
							argXPath.fixupVariables(m_vars, m_globals_size);
						}

						XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());
						funcObj.setArg(argValue, idx);
					}
				}
			}
			catch (WrongNumberArgsException ex) {
				throw new TransformerException("XPTY0004 : Wrong number of arguments provided, "
																							   + "during function call " + expandedFuncName + ".", srcLocator); 
			}

			result = funcObj.execute(xctxt);
		}
		else {
			throw new TransformerException("XPTY0004 : The number of arguments provided for "
																							+ "function call " + expandedFuncName + " is "
																							+ "incorrect. Required " + requiredArityStr + ", supplied " 
																							+ argListSize + ".", srcLocator); 
		}

		return result;
	}
	
	/**
	 * Method definition, to get XPath 3.1 dynamic function call syntax result,
	 * that gets result from the supplied XSL function declaration information, 
	 * using function call syntax within the originating XSL stylesheet.
	 * 
	 * @param functionRef					    An XSL stylesheet originating function
	 *                                          reference information.
	 * @param elemFunction					    An XSL stylesheet function compiled object                                         
	 * @param xctxt                             An XPath context object
	 * @param srcLocator                        An XSL transformation SourceLocator object
	 * @param contextNode                       An XPath context node handle
	 * @param prefixTable                       An XSL transformation namespace prefix table
	 * @return                                  The result of XPath expression evaluation
	 * @throws TransformerException
	 */
	private XObject getDfcResultFromXslFunctionDecl(XObject functionRef, ElemFunction elemFunction, XPathContext xctxt,
			                                        SourceLocator srcLocator, int contextNode, List<XMLNSDecl> prefixTable) throws TransformerException {
		
		XObject result = null;

		StylesheetRoot stylesheetRoot = functionRef.getXslStylesheetRoot();
		TransformerImpl transformerImpl = stylesheetRoot.getTransformerImpl();	    		  

		int funcArity = elemFunction.getArity();    	    	  

		if (m_argList == null) {
			m_argList = new ArrayList<>(); 
		}

		int argListSize = m_argList.size();

		if (argListSize == funcArity) {    	    		  
			ResultSequence argSequence = new ResultSequence();
			
			for (int idx = 0; idx < argListSize; idx++) {
				String argXPathStr = m_argList.get(idx);
				
				if (prefixTable != null) {
					argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
				}

				XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
				
				if (m_vars != null) {
					argXPath.fixupVariables(m_vars, m_globals_size);
				}

				XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());
				argSequence.add(argValue);
			}

			result = elemFunction.evaluateXslFunction(transformerImpl, argSequence);
		}
		else if (funcArity == 0) {
			ResultSequence argSequence = new ResultSequence();
			result = elemFunction.evaluateXslFunction(transformerImpl, argSequence);
		}
		else {
			QName funcName = elemFunction.getName();

			throw new TransformerException("XPTY0004 : The number of arguments provided for "
																						    + "stylesheet function call " + funcName.toString() + " is "
																							+ "incorrect. Required " + funcArity + ", supplied " 
																						    + argListSize + ".", srcLocator);  
		}

		return result;
	}
	
	/**
	 * Method definition, to get XPath 3.1 dynamic function call syntax result,
	 * that gets result from the supplied XML Schema simple type constructor function
	 * call, using function call syntax within the originating XSL stylesheet.
	 * 
	 * @param functionRef					    An XSL stylesheet originating function
	 *                                          reference information.                                        
	 * @param xctxt                             An XPath context object
	 * @param srcLocator                        An XSL transformation SourceLocator object
	 * @param contextNode                       An XPath context node handle
	 * @param prefixTable                       An XSL transformation namespace prefix table
	 * @return                                  The result of XPath expression evaluation
	 * @throws TransformerException
	 */
	private XObject getDfcResultFromSchemaSimpleTypeRef(XObject functionRef, XPathContext xctxt, SourceLocator srcLocator, 
			                                            int contextNode, List<XMLNSDecl> prefixTable) throws TransformerException {
		
		XObject result = null;

		XObject xObj = (((ResultSequence)functionRef)).item(0);
		XSSimpleTypeDecl xsSimpleTypeDecl = (XSSimpleTypeDecl)(xObj.getXsTypeDefinition());
		int argCount = m_argList.size();
		
		if (argCount == 1) {
			String argXPathStr = m_argList.get(0);
			
			if (prefixTable != null) {
				argXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(argXPathStr, prefixTable);
			}

			XPath argXPath = new XPath(argXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
			
			if (m_vars != null) {
				argXPath.fixupVariables(m_vars, m_globals_size);
			}

			XObject argValue = argXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());
			String argStrValue = XslTransformEvaluationHelper.getStrVal(argValue);
			
			try {
				// Validate, whether an XML Schema constructor function call argument,
				// is a valid instance of the relevant XML Schema simple type.
				
				xsSimpleTypeDecl.validate(argStrValue, null, null);
				
				result = argValue; 
			} 
			catch (InvalidDatatypeValueException ex) {
				throw new TransformerException("XPTY0004 : XPath dynamic function call $" + 
																						   m_funcRefVarName + "(" + argXPathStr + ") evaluation failed "
																						  + "with a type error : " + ex.getMessage(), srcLocator); 
			}
		}
		else {
			throw new TransformerException("XPTY0004 : XPath dynamic function call $" + m_funcRefVarName + "(..) has " + argCount + " "
																															      + "arguments. Expected 1.", srcLocator); 
		}

		return result;
	}

}
