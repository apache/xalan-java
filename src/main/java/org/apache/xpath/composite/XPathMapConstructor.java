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
package org.apache.xpath.composite;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.Vector;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.XMLNSDecl;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xml.dtm.DTMManager;
import org.apache.xpath.Expression;
import org.apache.xpath.ExpressionOwner;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathVisitor;
import org.apache.xpath.axes.LocPathIterator;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.Function2Args;
import org.apache.xpath.functions.Function3Args;
import org.apache.xpath.functions.FunctionOneArg;
import org.apache.xpath.functions.WrongNumberArgsException;
import org.apache.xpath.functions.XPathDynamicFunctionCall;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathArray;
import org.apache.xpath.objects.XPathMap;
import org.apache.xpath.objects.XString;
import org.apache.xpath.operations.XPathArrowOp;

import xml.xpath31.processor.types.XSDouble;
import xml.xpath31.processor.types.XSNumericType;
import xml.xpath31.processor.types.XSString;

/**
 * Class definition, that evaluates XPath 3.1 map expressions.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XPathMapConstructor extends Expression {
    
	private static final long serialVersionUID = 2664427126053000318L;
	
	/**
     * Class field, that represents java.util.Map object, corresponding
     * to an XPath 3.1 map object instance. 
	 */
	private Map<String, String> m_native_map = new HashMap<String, String>();
	
	/**
	 * This class field is used during, XPath.fixupVariables(..) action 
	 * as performed within object of this class.  
	 */    
	private Vector m_vars;
	  
	/**
	 * This class field is used during, XPath.fixupVariables(..) action 
	 * as performed within object of this class.  
	 */
	private int m_globals_size;
	
	// An XPath function call expression string, like mapExpr => funcCall(...), 
	// if available.
	private String m_suffixFuncStr = null;
    
	// Constant representing key for an xdm map entry
    private static final String KEY = "key";
    
    // Constant representing value for an xdm map entry
    private static final String VALUE = "value";        

    @Override
    public XObject execute(XPathContext xctxt) throws TransformerException {        
    	
    	XPathMap result = new XPathMap();
    	
    	SourceLocator srcLocator = xctxt.getSAXLocator();
        
    	List<XMLNSDecl> prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);
        
        Set<Entry<String, String>> mapEntrySet = m_native_map.entrySet();
        Iterator<Entry<String, String>> mapIter = mapEntrySet.iterator();
        
        while (mapIter.hasNext()) {
           Entry<String, String> mapEntry = mapIter.next();
           
           String xpathKeyStr = mapEntry.getKey();
           String xpathValueStr = mapEntry.getValue();
           
           if (prefixTable != null) {
        	  xpathKeyStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(xpathKeyStr, 
                                                                                                      prefixTable);        	  
           }
           
           XObject mapEntryKey = evaluateXPathExpression(xpathKeyStr, xctxt, KEY);
           
           if (mapEntryKey instanceof XString) {
        	  mapEntryKey = new XSString(((XString)mapEntryKey).str()); 
           }
           else if (mapEntryKey instanceof XNumber) {
        	  mapEntryKey = new XSDouble(((XNumber)mapEntryKey).num());  
           }
           
           if (result.get(mapEntryKey) != null) {
        	  String key1 = XslTransformEvaluationHelper.getStrVal(mapEntryKey);        	  
        	  
        	  throw new TransformerException("XQDY0137 : An xdm map cannot have a duplicate key. More than one "
        	  		                                                                                           + "map entry with key '" + key1 + "' is "
        	  		                                                                                           + "attempted to be added to an xdm map.", srcLocator);  
           }
           
           if (prefixTable != null) {
        	  xpathValueStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(xpathValueStr, 
                                                                                                       prefixTable);        	  
           }
           
           XObject mapEntryValue = evaluateXPathExpression(xpathValueStr, xctxt, VALUE);           
           
           result.put(mapEntryKey, mapEntryValue);
        }
        
        if (m_suffixFuncStr != null) {        	
        	return getResultAfterArrowOp(m_suffixFuncStr, xctxt, result, srcLocator, prefixTable);
        }
        
        return result;
    }

    @Override
    public void fixupVariables(Vector vars, int globalsSize) {
        m_vars = (Vector)(vars.clone());
        m_globals_size = globalsSize;
    }

	public Map<String, String> getNativeMap() {
		return m_native_map;
	}

	public void setNativeMap(Map<String, String> map) {
		this.m_native_map = map;
	}
	
    @Override
    public boolean deepEquals(Expression expr) {
        return false;
    }
    
    /**
     * 
     * @param xpathExprStr   XPath expression string to be evaluated
     * @param xctxt          XPath context
     * @param mapComponent   is either of strings "key", or "value"
     * @return               Result of XPath expression evaluation
     * 
     * @throws TransformerException
     */
    private XObject evaluateXPathExpression(String xpathExprStr, XPathContext xctxt, String mapComponentName) throws TransformerException {
    	XObject result = null;
    	
    	int contextNode = xctxt.getContextNode();
    	
    	SourceLocator srcLocator = xctxt.getSAXLocator();
    	
    	XPath xpathObj = new XPath(xpathExprStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
        
        Expression xpathExpr = xpathObj.getExpression();
    	
    	if (xpathExpr instanceof LocPathIterator) {    		
            LocPathIterator locPathIterator = (LocPathIterator)xpathExpr;
            
            DTMCursorIterator dtmIter = null;                     
            
            try {
                dtmIter = locPathIterator.asIterator(xctxt, contextNode);
            }
            catch (ClassCastException ex) {
                // no op
            }
            
            if (dtmIter != null) {
               int nextNode = DTM.NULL;
               int nodeCount = 0;
               
               XPathArray mapEntryValue = new XPathArray();
               
               while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {
            	   nodeCount++;
            	   
            	   if (KEY.equals(mapComponentName)) {
            	      if (nodeCount > 1) {
            		     throw new TransformerException("XPTY0004 : Key of a map cannot be a sequence of size greater than one.", srcLocator); 
            	      }
            	      else {
            	    	 result = new XMLNodeCursorImpl(nextNode, xctxt);
            	    	 
            	    	 return result;
            	      }
            	   }
            	   
                   XMLNodeCursorImpl xNodeSetItem = new XMLNodeCursorImpl(nextNode, xctxt);
                   
                   mapEntryValue.add(xNodeSetItem);
               }
               
               return mapEntryValue; 
            }
            else if (xpathExprStr.startsWith("$") && xpathExprStr.contains("[") && 
                                                                        xpathExprStr.endsWith("]")) {
                String varRefXPathExprStr = "$" + xpathExprStr.substring(1, xpathExprStr.indexOf('['));
                String xpathIndexExprStr = xpathExprStr.substring(xpathExprStr.indexOf('[') + 1, 
                                                                                    xpathExprStr.indexOf(']'));                
                XPath varXPathObj = new XPath(varRefXPathExprStr, srcLocator, xctxt.getNamespaceContext(), 
                                                                                                   XPath.SELECT, null);
                XObject varEvalResult = varXPathObj.execute(xctxt, xctxt.getCurrentNode(), xctxt.getNamespaceContext());
                
                XPath xpathIndexObj = new XPath(xpathIndexExprStr, srcLocator, xctxt.getNamespaceContext(), 
                                                                                                  XPath.SELECT, null);
                if (m_vars != null) {
                   xpathIndexObj.fixupVariables(m_vars, m_globals_size);
                }
                
                XObject arrIndexEvalResult = xpathIndexObj.execute(xctxt, xctxt.getCurrentNode(), 
                                                                                             xctxt.getNamespaceContext());
                
                if (varEvalResult instanceof ResultSequence) {
                    ResultSequence varEvalResultSeq = (ResultSequence)varEvalResult; 
                    
                    if (arrIndexEvalResult instanceof XNumber) {
                       double dValIndex = ((XNumber)arrIndexEvalResult).num();
                       
                       if (dValIndex == (int)dValIndex) {
                          XObject evalResult = varEvalResultSeq.item((int)dValIndex - 1);
                          
                          result = evalResult;                          
                          
                          return result;
                       }
                       else {
                           throw new TransformerException("XPTY0004 : an index value used with an xdm array reference, is not an integer.", srcLocator);  
                       }
                    }
                    else if (arrIndexEvalResult instanceof XSNumericType) {
                       String indexStrVal = ((XSNumericType)arrIndexEvalResult).stringValue();
                       double dValIndex = (Double.valueOf(indexStrVal)).doubleValue();
                       
                       if (dValIndex == (int)dValIndex) {
                          XObject evalResult = varEvalResultSeq.item((int)dValIndex - 1);
                          
                          result = evalResult;                          
                          
                          return result;
                       }
                       else {
                           throw new TransformerException("XPTY0004 : an index value used with an xdm array reference, is not an integer.", srcLocator);  
                       }
                    }
                    else {
                        throw new TransformerException("XPTY0004 : an index value used with an xdm array reference, is not numeric.", srcLocator);  
                    }
                }
            }
        }
    	else if (xpathExpr instanceof XPathSequenceConstructor) {
    		ResultSequence sequence = (ResultSequence)xpathExpr.execute(xctxt);
    		return sequence;
    	}
        else {
        	if (m_vars != null) {
               xpathObj.fixupVariables(m_vars, m_globals_size);
            }
            
        	XObject xPathExprPartResult = xpathObj.execute(xctxt, contextNode, 
                                                                           xctxt.getNamespaceContext());
            
            if (xPathExprPartResult instanceof XMLNodeCursorImpl) {
               DTMManager dtmMgr = (DTMManager)xctxt;
                
               XMLNodeCursorImpl xNodeSet = (XMLNodeCursorImpl)xPathExprPartResult;
               DTMCursorIterator sourceNodes = xNodeSet.iter();
                
               int nextNode = DTM.NULL;
               int nodeCount = 0;               
               
               while ((nextNode = sourceNodes.nextNode()) != DTM.NULL) {
            	  nodeCount++;
                  
            	  if (KEY.equals(mapComponentName)) {
            	     if (nodeCount > 1) {
            		    throw new TransformerException("XPTY0004 : Key of a map cannot be a sequence of size greater than one.", srcLocator); 
            	     }
            	     else {
            	    	result = new XMLNodeCursorImpl(nextNode, xctxt);
            	    	
            	    	return result;
            	     }
            	  }
                  else {
                	 result = new XMLNodeCursorImpl(nextNode, xctxt);
          	    	 
                	 return result; 
                  }
               }               
            }            
            else if (xPathExprPartResult instanceof ResultSequence) {
               ResultSequence inpResultSeq = (ResultSequence)xPathExprPartResult;
               
               if (KEY.equals(mapComponentName)) {
            	  if (inpResultSeq.size() > 1) {
            		 throw new TransformerException("XPTY0004 : Key of a map cannot be a sequence of size greater than one.", srcLocator); 
            	  }
            	  else if (inpResultSeq.size() == 1) {
            		 result = inpResultSeq.item(0);
            		 
            		 return result;
            	  }
               }
               
               return inpResultSeq;
            }
            else {
               return xPathExprPartResult;               
            }
        }
    	
    	return result;
    }

	public String getSuffixFuncStr() {
		return m_suffixFuncStr;
	}

	public void setSuffixFuncStr(String suffixFuncStr) {
		this.m_suffixFuncStr = suffixFuncStr;
	}
	
	/**
	 * Method definition, to apply a function compiled from the supplied XPath 
	 * expression string, using the supplied xdm map object as function's first argument.
	 * 
	 * @param xpathFuncExprString                       An XPath expression string, that is
	 *                                                  expected to compile to a function item.
	 * @param xctxt                                     An XPath context object
	 * @param xdmMap                                    The supplied xdm map object
	 * @param srcLocator                                An XSL transformation SourceLocator object 
	 * @param prefixTable                               An XML namespace binding prefix table list,
	 *                                                  for an XSL stylesheet.
	 * @return                                          Result of the function call.
	 * @throws TransformerException
	 */
	private XObject getResultAfterArrowOp(String xpathFuncExprString, XPathContext xctxt, XPathMap xdmMap, SourceLocator srcLocator,
                                                                                               List<XMLNSDecl> prefixTable) throws TransformerException {

		XObject result = null;

		xpathFuncExprString = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(xpathFuncExprString, prefixTable);

		org.apache.xpath.compiler.Compiler.m_verify_func_arg_count = false;        	
		XPath xpathObj = new XPath(xpathFuncExprString, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);        	
		org.apache.xpath.compiler.Compiler.m_verify_func_arg_count = true;

		if (m_vars != null) {
			xpathObj.fixupVariables(m_vars, m_globals_size);
		}
		
		Expression expr1 = xpathObj.getExpression();
		
		if (expr1 instanceof XPathDynamicFunctionCall) {
		   XPathDynamicFunctionCall dfc = (XPathDynamicFunctionCall)expr1;
		   
		   dfc.setArg0(xdmMap);
		   
		   result = dfc.execute(xctxt);
		}
		else if (expr1 instanceof XPathArrowOp) {
		   XPathArrowOp xpathArrowOp = (XPathArrowOp)expr1;
		   Expression expr_a = xpathArrowOp.getLeftOperand();
		   Expression expr_b = xpathArrowOp.getRightOperand();
		   
		   XObject result1 = null;
		   
		   if ((expr_a instanceof Function) && (expr_b instanceof Function)) {
			   if (expr_a instanceof Function3Args) {
				   try {
					   Function2Args func3Args = (Function2Args)expr_a;
					   func3Args.setArg(func3Args.getArg1(), 2);
					   func3Args.setArg(func3Args.getArg0(), 1);
					   func3Args.setArg(xdmMap, 0);

					   result1 = func3Args.execute(xctxt);
				   }
				   catch (WrongNumberArgsException ex) {
					   // No op  
				   } 
			   }
			   else if (expr_a instanceof Function2Args) {
				  try {
					  Function2Args func2Args = (Function2Args)expr_a;
					  func2Args.setArg(func2Args.getArg0(), 1);
					  func2Args.setArg(xdmMap, 0);
					  
					  result1 = func2Args.execute(xctxt);
				  }
				  catch (WrongNumberArgsException ex) {
					 // No op  
				  }
				  				   				   
			   }
               else if (expr_a instanceof FunctionOneArg) {
            	  try {
            		  FunctionOneArg funcOneArg = (FunctionOneArg)expr_a;
            		  funcOneArg.setArg(xdmMap, 0);
 					  
 					  result1 = funcOneArg.execute(xctxt);
 				  }
 				  catch (WrongNumberArgsException ex) {
 					 // No op  
 				  } 
			   }
			   
               if (expr_b instanceof Function3Args) {
            	   try {
					   Function2Args func3Args = (Function2Args)expr_b;
					   func3Args.setArg(func3Args.getArg1(), 2);
					   func3Args.setArg(func3Args.getArg0(), 1);
					   func3Args.setArg(result1, 0);

					   result = func3Args.execute(xctxt);
				   }
				   catch (WrongNumberArgsException ex) {
					   // No op  
				   }
			   }
			   else if (expr_b instanceof Function2Args) {
				   try {
					   Function2Args func2Args = (Function2Args)expr_b;
					   func2Args.setArg(func2Args.getArg0(), 1);
					   func2Args.setArg(result1, 0);

					   result = func2Args.execute(xctxt);
				   }
				   catch (WrongNumberArgsException ex) {
					  // No op 
				   }
			   }
               else if (expr_b instanceof FunctionOneArg) {
            	   try {
            		   FunctionOneArg funcOneArg = (FunctionOneArg)expr_b;
            		   funcOneArg.setArg(result1, 0);

            		   result = funcOneArg.execute(xctxt);
            	   }
            	   catch (WrongNumberArgsException ex) {
            		   // No op  
            	   }
			   }
		   }
		}
		else {
			Function function = (Function)expr1;		

			if (function instanceof Function3Args) {
				Function3Args funcThreeArgs = (Function3Args)function;

				Expression arg0 = funcThreeArgs.getArg0();
				Expression arg1 = funcThreeArgs.getArg1();

				funcThreeArgs.setArg0(xdmMap);

				try {
					if (arg0 != null) {
						funcThreeArgs.setArg(arg0, 1);
					}

					if (arg1 != null) {
						funcThreeArgs.setArg(arg1, 2);
					}
				}
				catch (WrongNumberArgsException ex) {
					throw new TransformerException("FORX0003 : An error occured, during evaluation for XPath operator =>.", srcLocator);
				}

				result = funcThreeArgs.execute(xctxt);
			}
			else if (function instanceof Function2Args) {
				Function2Args funcTwoArgs = (Function2Args)function;
				Expression arg1 = funcTwoArgs.getArg1();

				if (arg1 != null) {
					throw new TransformerException("FORX0003 : The function's second argument cannot be provided "
																												 + "lexically for an XPath function of arity two with evaluation using "
																												 + "XPath operator =>.", srcLocator); 
				}
				else {     		
					Expression arg0 = funcTwoArgs.getArg0();
					funcTwoArgs.setArg0(xdmMap);

					try {     		   
						funcTwoArgs.setArg(arg0, 1);
					} 
					catch (WrongNumberArgsException ex) {
						throw new TransformerException("FORX0003 : An error occured, during evaluation for XPath operator =>.", srcLocator);
					}

					result = funcTwoArgs.execute(xctxt);
				}
			}
			else if (function instanceof FunctionOneArg) {
				FunctionOneArg funcOneArg = (FunctionOneArg)function;
				Expression arg0 = funcOneArg.getArg0();

				if (arg0 != null) {
					throw new TransformerException("FORX0003 : The function's 1st argument cannot be provided lexically "
							+ "for an XPath function of arity 1 with evaluation using "
							+ "operator =>.", srcLocator); 
				}
				else {
					funcOneArg.setArg0(xdmMap);

					result = funcOneArg.execute(xctxt);
				}
			}
	    }

		if (result == null) {
			result = new ResultSequence();	
		}

		return result;
    }
	
	@Override
    public void callVisitors(ExpressionOwner owner, XPathVisitor visitor) {
       // no op
    }

}
