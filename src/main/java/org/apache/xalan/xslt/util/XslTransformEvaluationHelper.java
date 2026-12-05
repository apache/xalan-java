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
package org.apache.xalan.xslt.util;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.stream.IntStream;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;
import javax.xml.transform.dom.DOMSource;

import org.apache.xalan.processor.StylesheetHandler;
import org.apache.xalan.templates.Constants;
import org.apache.xalan.templates.ElemFunction;
import org.apache.xalan.templates.ElemTemplate;
import org.apache.xalan.templates.ElemTemplateElement;
import org.apache.xalan.templates.Stylesheet;
import org.apache.xalan.templates.StylesheetRoot;
import org.apache.xalan.templates.TemplateList;
import org.apache.xalan.templates.XMLNSDecl;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xml.dtm.DTMManager;
import org.apache.xml.serializer.CharacterMapConfig;
import org.apache.xml.utils.PrefixResolver;
import org.apache.xml.utils.PrefixResolverDefault;
import org.apache.xml.utils.QName;
import org.apache.xml.utils.XMLString;
import org.apache.xpath.Expression;
import org.apache.xpath.ExpressionNode;
import org.apache.xpath.XPathCollationSupport;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathStaticContext;
import org.apache.xpath.axes.LocPathIterator;
import org.apache.xpath.axes.SelfIteratorNoPredicate;
import org.apache.xpath.composite.XPathForExpr;
import org.apache.xpath.composite.XPathSequenceConstructor;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.WrongNumberArgsException;
import org.apache.xpath.functions.XSL3FunctionService;
import org.apache.xpath.functions.XSLFunctionBuilder;
import org.apache.xpath.functions.datetime.FuncAdjustDateTimeToTimezone;
import org.apache.xpath.functions.datetime.FuncAdjustDateToTimezone;
import org.apache.xpath.functions.datetime.FuncAdjustTimeToTimezone;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XBoolean;
import org.apache.xpath.objects.XBooleanStatic;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XNumber;
import org.apache.xpath.objects.XObject;
import org.apache.xpath.objects.XPathArray;
import org.apache.xpath.objects.XString;
import org.apache.xpath.objects.XdmAttributeItem;
import org.apache.xpath.objects.XdmNamespaceItem;
import org.apache.xpath.operations.Variable;
import org.apache.xpath.operations.VcEquals;
import org.apache.xpath.operations.XPathRange;
import org.apache.xpath.operations.XPathSimpleMapOperator;
import org.apache.xpath.patterns.NodeTest;
import org.apache.xpath.types.DateTimeUtil;
import org.w3c.dom.Attr;
import org.w3c.dom.DOMConfiguration;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.bootstrap.DOMImplementationRegistry;
import org.w3c.dom.ls.DOMImplementationLS;
import org.w3c.dom.ls.LSSerializer;
import org.xml.sax.InputSource;

import xml.xpath31.processor.types.XSAnyAtomicType;
import xml.xpath31.processor.types.XSAnyType;
import xml.xpath31.processor.types.XSAnyURI;
import xml.xpath31.processor.types.XSBoolean;
import xml.xpath31.processor.types.XSDate;
import xml.xpath31.processor.types.XSDateTime;
import xml.xpath31.processor.types.XSDayTimeDuration;
import xml.xpath31.processor.types.XSDecimal;
import xml.xpath31.processor.types.XSDuration;
import xml.xpath31.processor.types.XSInteger;
import xml.xpath31.processor.types.XSNumericType;
import xml.xpath31.processor.types.XSString;
import xml.xpath31.processor.types.XSTime;
import xml.xpath31.processor.types.XSUntypedAtomic;

/**
 * A class definition, that has few utility methods that provide 
 * support for Xalan-J's XSLT 3.0 transformation processor implementation.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XslTransformEvaluationHelper {
        
	/**
     * Method definition, to do, given an xdm input sequence, expand the 
     * sequence to produce a new sequence none of whose items are sequence 
     * or array with cardinality greater than one.
     */
    public static void expandResultSequence(ResultSequence seqToBeExpanded, 
                                                                  ResultSequence result) {               
    	int size1 = seqToBeExpanded.size();
    	
    	for (int idx = 0; idx < size1; idx++) {
          XObject seqItem = seqToBeExpanded.item(idx);
          
          if (seqItem instanceof ResultSequence) {
             expandResultSequence((ResultSequence)seqItem, result); 
          }          
          else if (seqItem instanceof XPathArray) {
             ResultSequence rSeq = ((XPathArray)seqItem).atomize();
             int size2 = rSeq.size();
             
             for (int idx2 = 0; idx2 < size2; idx2++) {
            	XObject xObject2 = rSeq.item(idx2);            	
            	result.add(xObject2);
             }
          }
          else {
             result.add(seqItem);
          }
       }
    }
    
    /**
     * Method definition, to do, given an XPath expression string, replace 
     * XML namespace uri references within XPath expression string, with 
     * the corresponding declared XML namespace prefixes, using information 
     * from the supplied XML namespace prefix table.
     */
    public static String replaceXmlNsUrisWithPrefixesXPathStr(String xpathExprStr, List<XMLNSDecl> nsPrefixTable) {
       
       String result = xpathExprStr;
       
       int size1 = nsPrefixTable.size();
       
       for (int idx = 0; idx < size1; idx++) {
          XMLNSDecl xmlNSDecl = nsPrefixTable.get(idx);
          String prefix = xmlNSDecl.getPrefix();
          String uri = xmlNSDecl.getURI();
          result = result.replace(uri + ":", prefix + ":");
       }
       
       result = result.replace(XMLConstants.XML_NS_URI + ":", "xml:");
       
       return result; 
    }
    
    /**
     * Method definition, to get XML namespace prefix from uri, declared 
     * within XSL transformation context. 
     */
    public static String getPrefixFromNsUri(String nsUri, List<XMLNSDecl> nsPrefixTable) {    	
    	
    	String result = null;

    	if (nsUri != null) {
    		int size1 = nsPrefixTable.size();
    		
    		for (int idx = 0; idx < size1; idx++) {
    			XMLNSDecl xmlNSDecl = nsPrefixTable.get(idx);
    			
    			if (nsUri.equals(xmlNSDecl.getURI())) {
    				result = xmlNSDecl.getPrefix();
    				
    				break;
    			}
    		}
    	}

    	return result; 
    }
    
    /**
     * Method definition, to get XML namespace uri from prefix, declared 
     * within XSL transformation context. 
     */
    public static String getNsUriFromPrefix(String prefix, List<XMLNSDecl> nsPrefixTable) {
    	
    	String result = null;

    	if (prefix != null) {    		
    		int size1 = nsPrefixTable.size();
    		
    		for (int idx = 0; idx < size1; idx++) {
    			XMLNSDecl xmlNSDecl = nsPrefixTable.get(idx);
    			
    			if (prefix.equals(xmlNSDecl.getPrefix())) {
    				result = xmlNSDecl.getURI();
    				
    				break;
    			}
    		}
    	}

    	return result; 
    }
    
    /**
     * Method definition, to get string value for an 
     * XPath 3.1 supplied xdm item.
     * 
     * @param xObj                  An XPath 3.1 supplied xdm item
     * @return                      The computed string value
     */
    public static String getStrVal(XObject xObj) {       
       
       String result = null;
       
       if (xObj instanceof XSDecimal) {    	  
    	  result = (((XSDecimal)xObj).getValue()).toPlainString();
    	  int idx1 = result.indexOf('.');
    	  
    	  if (idx1 > -1) {
    		  // Removing trailing 0's from rhs of decimal point, 
    		  // for string value.
    		  
    		  String prefix = result.substring(0, idx1);
    		  String suffix = result.substring(idx1 + 1);
    		  int suffixLength = suffix.length();
    		  int idx2 = suffixLength;
    		  
    		  for (idx2 = (suffixLength - 1); idx2 > -1; idx2--) {
    			  if (suffix.charAt(idx2) != '0') {
    				  break; 
    			  }
    		  }
    		  
    		  suffix = suffix.substring(0, idx2 + 1);
    		  result = (suffix.length() > 0) ? (prefix + "." + suffix) : prefix;
    	  }
       }
       else if (xObj instanceof XSDateTime) {
     	  result = DateTimeUtil.getXSDateTimeStrValue((XSDateTime)xObj);    	
       }
       else if (xObj instanceof XSAnyType) {
          result = ((XSAnyType)xObj).stringValue();    
       }
       else {
          result = xObj.str();  
       }
       
       return result;
    }
    
    /**
     * Method definition, to add the supplied xdm item to result 
     * sequence, if the supplied xdm item already doesn't exist 
     * within the result sequence.
     *  
     * @throws TransformerException 
     */
    public static void addItemToResultSequence(ResultSequence resultSeq, XObject inpItem, 
                                                                     boolean cardinalityCheck, XPathContext xctxt) throws TransformerException {
        if (cardinalityCheck) {
            if (resultSeq.size() == 0) {                     
                resultSeq.add(inpItem);    
            }
            else if (!contains(resultSeq, inpItem, null, null, xctxt)) {
                resultSeq.add(inpItem);
            }   
        }
        else {
            resultSeq.add(inpItem);   
        }
    }
    
    /**
     * Method definition, to add the supplied xdm item to result 
     * sequence, if the supplied xdm item already doesn't exist 
     * within the result sequence.
     *  
     * @throws TransformerException 
     */
    public static void addItemToResultSequence(ResultSequence resultSeq, XObject inpItem, 
                                                                     boolean cardinalityCheck,
                                                                     String collationUri,
                                                                     XPathCollationSupport xpathCollationSupport,
                                                                     XPathContext xctxt) throws TransformerException {
        if (cardinalityCheck) {
            if (resultSeq.size() == 0) {                     
                resultSeq.add(inpItem);    
            }
            else if (!contains(resultSeq, inpItem, collationUri, xpathCollationSupport, xctxt)) {
                resultSeq.add(inpItem);
            }   
        }
        else {
            resultSeq.add(inpItem);   
        }
    }
    
    /**
     * Method definition, to do, given an XObject object instance, 
     * get XObject contents as a ResultSequence object.  
     */
    public static ResultSequence getResultSequenceFromXObject(XObject xObject, XPathContext xctxt) {        
        
        ResultSequence resultSeq = new ResultSequence();
        
        if (xObject instanceof XMLNodeCursorImpl) {
           XMLNodeCursorImpl nodeSet = (XMLNodeCursorImpl)xObject;
            
           DTMCursorIterator dtmIter = nodeSet.iterRaw();
           
           int nextNode = DTM.NULL;
           
           while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {
              XMLNodeCursorImpl xdmNode = new XMLNodeCursorImpl(nextNode, xctxt);
              resultSeq.add(xdmNode);
           }
        }
        else if (xObject instanceof ResultSequence) {
           ResultSequence rSeq = (ResultSequence)xObject;
           
           int size1 = rSeq.size();
           
           for (int idx = 0; idx < size1; idx++) {
              resultSeq.add(rSeq.item(idx)); 
           }
        }
        else {
           resultSeq.add(xObject);
        }
        
        return resultSeq;
    }
    
    /**
     * Method definition, to convert an xdm sequence to a node set.
     */
    public static XMLNodeCursorImpl getXNodeSetFromResultSequence(ResultSequence resultSeq, DTMManager dtmMgr) {
        
        XMLNodeCursorImpl result = null;
        
        List<Integer> dtmNodeHandleList = new ArrayList<Integer>();
        
        int rSeqLength = resultSeq.size();
        
        for (int idx = 0; idx < rSeqLength; idx++) {
           XObject xObj = resultSeq.item(idx);
           
           if (xObj instanceof XMLNodeCursorImpl) {
              int nodeDtmHandle = (((XMLNodeCursorImpl)xObj).iter()).nextNode();
              dtmNodeHandleList.add(nodeDtmHandle);
           }
           else if (xObj instanceof XdmAttributeItem) {
        	   XdmAttributeItem xdmAttributeItem = (XdmAttributeItem)xObj;        	           	   
        	   DTM dtm = dtmMgr.getXmlShallowDTMTree(null, xdmAttributeItem, null);
        	   int docNodeHandle = dtm.getDocument();
        	   int docElemHandle = dtm.getFirstChild(docNodeHandle);
        	   String attrNamespace = xdmAttributeItem.getAttrNodeNs();
        	   String localName = xdmAttributeItem.getAttrLocalName();
        	   int attNodeHandle = dtm.getAttributeNode(docElemHandle, attrNamespace, localName);
        	   dtmNodeHandleList.add(attNodeHandle);
           }
           else if (xObj instanceof XdmNamespaceItem) {
        	   XdmNamespaceItem xdmNamespaceItem = (XdmNamespaceItem)xObj;
        	   DTM dtm = dtmMgr.getXmlShallowDTMTree(null, null, xdmNamespaceItem);
        	   int docNodeHandle = dtm.getDocument();
        	   int docElemHandle = dtm.getFirstChild(docNodeHandle);
        	   String localName = xdmNamespaceItem.getNamespaceNodeName();
        	   int nsNodeHandle = dtm.getAttributeNode(docElemHandle, "http://www.w3.org/2000/xmlns/", localName);
        	   dtmNodeHandleList.add(nsNodeHandle);
           }
           else {
              break; 
           }
        }
        
        if (dtmNodeHandleList.size() == rSeqLength) {
           result = new XMLNodeCursorImpl(dtmNodeHandleList, dtmMgr);
        }
        
        return result; 
    }
    
    /**
     * Method definition, to do, given a compiled XPath expression and an 
     * XPath context object, find the sum of values of xdm items represented 
     * by the provided compiled XPath expression object. 
     */
    public static XNumber getSumOfValues(Expression expr, XPathContext xctxt) throws 
                                                                  javax.xml.transform.TransformerException {        
        double sum = 0.0;    
        
        if (expr instanceof Variable) {
           Variable xslVariable = (Variable)expr;
           XObject resultObj = xslVariable.execute(xctxt);           
           
           if (resultObj instanceof XMLNodeCursorImpl) {
        	   XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)resultObj;
        	   int pos;

        	   DTMCursorIterator nodes = xmlNodeCursorImpl.iter();

        	   while ((pos = nodes.nextNode()) != DTM.NULL) {
        		   DTM dtm = nodes.getDTM(pos);
        		   XMLString xmlStr = dtm.getStringValue(pos);

        		   if (xmlStr != null) {
        			   sum += xmlStr.toDouble();
        		   }
        	   }
           }
           else if (resultObj instanceof ResultSequence) {
        	   ResultSequence resultSeq = (ResultSequence)resultObj;
        	   sum = sumResultSequence(resultSeq);          
           }
        }
        else if (expr instanceof Function) {
           XObject resultObj = ((Function)expr).execute(xctxt);
           
           if (resultObj instanceof ResultSequence) {
              ResultSequence resultSeq = (ResultSequence)resultObj;
              sum = sumResultSequence(resultSeq);          
           }
           else if (resultObj instanceof XNumber) {
        	  sum = ((XNumber)resultObj).num(); 
           }
           else if (resultObj instanceof XSNumericType) {
        	  String str1 = ((XSNumericType)resultObj).stringValue();
        	  
        	  sum = Double.valueOf(str1);
           }
        }
        else if (expr instanceof XPathForExpr) {
           XPathForExpr forExpr = (XPathForExpr)expr;
           ResultSequence forExprResult = (ResultSequence)(forExpr.execute(xctxt));
           sum = sumResultSequence(forExprResult);
        }
        else if (expr instanceof XPathSequenceConstructor) {
           XPathSequenceConstructor simpleSeqConstructor = (XPathSequenceConstructor)expr;
           ResultSequence seqCtrEvalResult = (ResultSequence)(simpleSeqConstructor.
                                                                                execute(xctxt));
           sum = sumResultSequence(seqCtrEvalResult);
        }
        else if (expr instanceof XPathSimpleMapOperator) {
           XPathSimpleMapOperator simpleMapOperator = (XPathSimpleMapOperator)expr;
           ResultSequence simpleMapOperatorResult = (ResultSequence)(simpleMapOperator.
                                                                                  execute(xctxt));
           sum = sumResultSequence(simpleMapOperatorResult);
        }
        else if (expr instanceof XPathRange) {
        	XPathRange rangeExpr = (XPathRange)expr;
            ResultSequence simpleMapOperatorResult = (ResultSequence)(rangeExpr.execute(xctxt));
            sum = sumResultSequence(simpleMapOperatorResult);
        }
        else if (expr instanceof LocPathIterator) {
           int pos;
            
           DTMCursorIterator nodes = expr.asIterator(xctxt, xctxt.getCurrentNode());

           while ((pos = nodes.nextNode()) != DTM.NULL) {
              DTM dtm = nodes.getDTM(pos);
              XMLString xmlStr = dtm.getStringValue(pos);

              if (xmlStr != null) {
                 sum += xmlStr.toDouble();
              }
           }
           
           nodes.detach();
        }
        else {
           XObject xObj = expr.execute(xctxt);                      
           
           if (xObj instanceof XSNumericType) {
        	  String str1 = ((XSNumericType)xObj).stringValue();
        	  
        	  sum = Double.valueOf(str1);
           }
           else if (xObj instanceof XNumber) {
        	  sum = ((XNumber)xObj).num();   
           }
        }

        return new XNumber(sum);    
    }
    
    /**
     * Method definition, to do, given a compiled XPath expression object 
     * and an XPath context object, find the count of xdm items represented by the 
     * provided compiled XPath expression object.  
     */
    public static XSInteger getXPathExprResultSize(Expression xpathExpr, XPathContext xctxt) throws 
                                                                                            javax.xml.transform.TransformerException {
        
    	XSInteger result = null;    	    
    	
    	XObject xObj = null;
    	
    	if (xpathExpr instanceof SelfIteratorNoPredicate) {
    		XObject contextItem = xctxt.getXPath3ContextItem();
    		
    		if (contextItem != null) {
    			xObj = contextItem;  
    		}
    		else {
    			xObj = xpathExpr.execute(xctxt); 
    		}
    	}
    	else {  
    		xObj = xpathExpr.execute(xctxt);
    	}
    	
    	if (xObj instanceof ResultSequence) {
     	   int size1 = XslTransformEvaluationHelper.getSequenceLength((ResultSequence)xObj);
     	   
     	   result = new XSInteger(size1 + "");
     	}
     	else if (xObj instanceof XMLNodeCursorImpl) {
     	   result = new XSInteger((((XMLNodeCursorImpl)xObj).getLength()) + ""); 
     	}
     	else {
     	   result = new XSInteger("1");
     	}
    	
    	return result;
    }
    
    /**
     * Method definition, to check whether a 'ResultSequence' object, 
     * contains a specified xdm item.
     */
    public static boolean contains(ResultSequence resultSeq, XObject srch, String collationUri,
    		                                                                   XPathCollationSupport xpathCollationSupport,
    		                                                                   XPathContext xctxt) throws TransformerException {
       
    	boolean result = false;

    	int size1 = resultSeq.size();
    	
    	for (int idx = 0; idx < size1; idx++) {
    		XObject resultSeqItem = resultSeq.item(idx);

    		if (collationUri != null) {    			    			
    			String str1 = XslTransformEvaluationHelper.getStrVal(resultSeqItem);
    			String str2 = XslTransformEvaluationHelper.getStrVal(srch);
    					
    			int cmpResult = xpathCollationSupport.compareStringsUsingCollation(str1, str2, collationUri);
    			
    			if (cmpResult == 0) {
					result = true;

					break;    			
				}
    		}
    		else {
    			VcEquals vcEquals = new VcEquals();
    			
    			if (resultSeqItem instanceof XSDateTime) {
    			   XSDateTime xsDateTime = (XSDateTime)resultSeqItem;
    			   
    			   if (!xsDateTime.isDateTimeTimezoned()) {
    				  resultSeqItem = adjustXsDateTimeToImplicitTimezone(xsDateTime, xctxt);
    			   }
    			}
    			else if (resultSeqItem instanceof XSDate) {
    				XSDate xsDate = (XSDate)resultSeqItem;

    				if (!xsDate.isDateTimezoned()) {
    				   resultSeqItem = adjustXsDateToImplicitTimezone(xsDate, xctxt); 
    				}
    			}
    			else if (resultSeqItem instanceof XSTime) {
    				XSTime xsTime = (XSTime)resultSeqItem;

    				if (!xsTime.isTimetimezoned()) {
    				   resultSeqItem = adjustXsTimeToImplicitTimezone(xsTime, xctxt); 
    				}
    			}
    			
    			if (srch instanceof XSDateTime) {
     			   XSDateTime xsDateTime = (XSDateTime)srch;
     			   
     			   if (!xsDateTime.isDateTimeTimezoned()) {
     				  srch = adjustXsDateTimeToImplicitTimezone(xsDateTime, xctxt);
     			   }
     			}
     			else if (srch instanceof XSDate) {
     				XSDate xsDate = (XSDate)srch;

     				if (!xsDate.isDateTimezoned()) {
     					srch = adjustXsDateToImplicitTimezone(xsDate, xctxt); 
     				}
     			}
     			else if (srch instanceof XSTime) {
     				XSTime xsTime = (XSTime)srch;

     				if (!xsTime.isTimetimezoned()) {
     					srch = adjustXsTimeToImplicitTimezone(xsTime, xctxt); 
     				}
     			}
    			
    			vcEquals.setLeftRight(resultSeqItem, srch);

    			try {
    				XObject xObj1 = vcEquals.execute(xctxt);

    				if ((xObj1 != null) && xObj1.bool()) {
    					result = true;

    					break;    			
    				}
    			}
    			catch (TransformerException ex) {
    				// No op
    			}
    		}
    	}

    	return result;       
     }
    

    /**
     * Method definition, to serialize an XML DOM node, to XML 
     * string value.
     *  
     * @param node                         The supplied XML node object
     * @return                             An XML string value
     * @throws Exception
     */
    public static String serializeXmlDomElementNode(Node node) throws Exception {
    	
    	String result = null;

    	DOMImplementationLS domImplLS = (DOMImplementationLS)((DOMImplementationRegistry.
    																				 newInstance()).getDOMImplementation("LS"));    	
    	LSSerializer lsSerializer = domImplLS.createLSSerializer();
    	DOMConfiguration domConfig = lsSerializer.getDomConfig();
    	domConfig.setParameter(XSL3FunctionService.XML_DOM_FORMAT_PRETTY_PRINT, Boolean.TRUE);
    	result = lsSerializer.writeToString(node);
    	result = result.replaceFirst(XSL3FunctionService.UTF_16, XSL3FunctionService.UTF_8);
        		
    	return result;
    }
    
    /**
     * Method definition, to check whether an XSL xsl:with-param/xsl:param 
     * tunnel attribute's value is true (i.e, having string 
     * values "yes", "true", or "1").
     */
    public static boolean isTunnelAttributeYes(String val) {
       
       boolean result = false;
       
       if (val != null) {
    	  result = (val.equals("yes") || val.equals("true") || val.equals("1"));
       }
       
       return result;
    }
    
    /**
     * Method definition, to check whether all the values of the 
     * supplied input sequence are XPath atomic values.
     * 
     * @param resultSeq				The supplied XPath sequence object
     * @return						boolean value true or false
     */
    public static boolean isXdmSequenceContainsAtomicValues(ResultSequence resultSeq) {
    	
    	boolean result = true;
    	
    	int size1 = resultSeq.size();
    	
    	for (int idx = 0; idx < size1; idx++) {
    		XObject seqItem = resultSeq.item(idx);
    		
    		if (!((seqItem instanceof XNumber) || (seqItem instanceof XBooleanStatic) || (seqItem instanceof XBoolean) || 
						        				  (seqItem instanceof XSBoolean) || (seqItem instanceof XString) || 
						        				  (seqItem instanceof XSAnyAtomicType))) {
    			result = false;

    			break;
    		}
    	}
    	
    	return result;
    }
    
    /**
     * Method definition, to check whether all the values of the 
     * supplied input sequence are XPath node references.
     * 
     * @param resultSeq				The supplied XPath sequence object
     * @return						boolean value true or false
     */
    public static boolean isSequenceContainsAllXdmNodes(ResultSequence resultSeq) {
    	
    	boolean result = true;
    	
    	int size1 = resultSeq.size();
    	
    	for (int idx = 0; idx < size1; idx++) {
    		XObject seqItem = resultSeq.item(idx);
    		
    		if (!(seqItem instanceof XMLNodeCursorImpl)) {
    			result = false;

    			break;
    		}
    	}
    	
    	return result;
    }
    
    /**
     * Method definition, to do xsl:character-map transformation
     * on the supplied string value, using a CharacterMapConfig 
     * run-time object. 
     * 
     * @param strValue					Supplied string value
     * @param charMapConfig				CharacterMapConfig run-time object
     * @return							The modified string value after doing
     *                                  xsl:character-map transformation.
     */
    public static String characterMapTransformation(String strValue, CharacterMapConfig charMapConfig) {    	
    	
    	String result = strValue;    	
    	
    	Map<Integer, String> hashMap1 = charMapConfig.getCharMap();
    	Set<Integer> charSet = hashMap1.keySet();
    	Iterator<Integer> iter = charSet.iterator();    	
    	
    	while (iter.hasNext()) {
    		Integer targetCodePoint = iter.next();
    		String replacementStr = hashMap1.get(targetCodePoint);    	    		    		    		
    		StringBuffer strBuffer = new StringBuffer();
    		IntStream resultCodePointIntStream = result.codePoints();
    		int[] resultCodePointArr = resultCodePointIntStream.toArray();
    		
    		for (int idx = 0; idx < resultCodePointArr.length; idx++) {
    			int codePoint = resultCodePointArr[idx];
    			
    			if (codePoint == targetCodePoint) { 
    				strBuffer.append(replacementStr);
    			} 
    			else {
    				strBuffer.appendCodePoint(codePoint);
    			}
    		}
    		
    		result = strBuffer.toString(); 
    	}

    	return result;
    }
    
    /**
     * Method definition, to get xsl:function's compiled ElemFunction object, 
     * given a NodeTest expression.  
     * 
     * @param nodeTest							   A NodeTest object instance constructed from XPath 
     *                                             named function reference like fn0:abc#1.
     * @param srcLocator						   SourceLocator object in XPath context
     * @return									   An ElemFunction object if available, otherwise null
     * 
     * @throws javax.xml.transform.TransformerException
     */
    public static ElemFunction getElemFunctionFromNodeTestExpression(NodeTest nodeTest, SourceLocator srcLocator) 
    																							               throws javax.xml.transform.TransformerException {

    	ElemFunction result = null;

    	String funcNameRef = nodeTest.getLocalName();
    	String funcNamespace = nodeTest.getNamespace();
    	
    	String funcExpandedNameStr = null;
		
		if (funcNamespace != null) {
		   funcExpandedNameStr = "Q{" + funcNamespace + "}" + funcNameRef;  
		}
		else {
		   funcExpandedNameStr = funcNameRef; 
		}

    	ExpressionNode expressionNode = nodeTest.getExpressionOwner();
    	ExpressionNode stylesheetRootNode = null;
    	
    	while (expressionNode != null) {
    		stylesheetRootNode = expressionNode;
    		expressionNode = expressionNode.exprGetParent();                     
    	}

    	StylesheetRoot stylesheetRoot = (StylesheetRoot)stylesheetRootNode;  	    	  

    	if (stylesheetRoot != null) {
    		TemplateList templateList = stylesheetRoot.getTemplateListComposed();  		  
    		XSL3FunctionService xslFunctionService = XSLFunctionBuilder.getXSLFunctionService();  		  
    		
    		if (xslFunctionService.isFuncArityWellFormed(funcNameRef)) {        	   
    			int hashCharIdx = funcNameRef.indexOf('#');
    			String funcNameRef2 = funcNameRef.substring(0, hashCharIdx);
    			int funcArity = Integer.valueOf(funcNameRef.substring(hashCharIdx + 1));        		   
    			
    			ElemTemplate elemTemplate = templateList.getXslFunction(new QName(funcNamespace, funcNameRef2), funcArity);        		   
    			
    			if (elemTemplate != null) {
    				result = (ElemFunction)elemTemplate;
    				
    				int xslFuncDefnParamCount = result.getArity();                      
    				String str = funcNameRef.substring(hashCharIdx + 1);
    				int funcRefParamCount = (Integer.valueOf(str)).intValue();
    				
    				if (funcRefParamCount != xslFuncDefnParamCount) {    					    					
    					throw new TransformerException("XPST0017 : An XPath 3.1 named function reference " + funcExpandedNameStr + " cannot resolve to a function "
    																													                                          + "definition.", srcLocator); 
    				}
    			}
    			else {
    				throw new TransformerException("XPST0017 : An XPath 3.1 named function reference " + funcExpandedNameStr + " cannot resolve to a function "
			                                                                                                                                                  + "definition.", srcLocator);
    			}
    		}
    		else {
    			throw new TransformerException("XPST0017 : An XPath 3.1 named function reference " + funcExpandedNameStr + " cannot resolve to a function "
    																															                          + "definition.", srcLocator);
    		}
    	}

    	return result;  	  
    }
    
    /**
     * Method definition, to strip XML namespace nodes recursively
     * from the supplied XMLNodeCursorImpl node set object.
     * 
     * @param nodeSet					The supplied XMLNodeCursorImpl node set object
     * @param xctxt					    An XPath context object
     */
    public static XMLNodeCursorImpl stripNsNodesFromXdmElementNode(XMLNodeCursorImpl nodeSet, XPathContext xctxt) throws TransformerException {
 	   
 	   XMLNodeCursorImpl result = null;
 	   
 	   int nodeHandle = nodeSet.asNode(xctxt);
 	   DTM dtm = xctxt.getDTM(nodeHandle);
 	   Node node = dtm.getNode(nodeHandle);
 	   String xmlStr = null;
 	   
 	   SourceLocator srcLocator = xctxt.getSAXLocator();
 	   
 	   try {
 		   xmlStr = XslTransformEvaluationHelper.serializeXmlDomElementNode(node);
 		   
 		   System.setProperty(Constants.XML_DOCUMENT_BUILDER_FACTORY_KEY, Constants.XML_DOCUMENT_BUILDER_FACTORY_VALUE);
 		  
 		   DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
 		   dbFactory.setNamespaceAware(true);
 		   DocumentBuilder docBuilder = dbFactory.newDocumentBuilder();
 		   
 		   StringReader strReader = new StringReader(xmlStr);
 		   InputSource inpSource = new InputSource(strReader);
 		   Document document = docBuilder.parse(inpSource);
 		   stripNsNodesFromXmlDocument(document.getDocumentElement());

 		   DTMManager dtmManager = xctxt.getDTMManager();
 		   DTM resultDtm = dtmManager.getDTM(new DOMSource(document), true, null, false, false);
 		   int resultNodeHandle = resultDtm.getDocument();

 		   result = new XMLNodeCursorImpl(resultNodeHandle, xctxt);
 	   }
 	   catch (Exception ex) {
 		   throw new TransformerException(ex.getMessage(), srcLocator); 
 	   }
 	   
 	   return result;
    }
    
    /**
     * Method definition, to construct a string value of required 
     * length, comprising a sequence of character '0'.
     * 
     * @param strLength				The length of the desired string 
     *                              value.
     * @return                      The string value constructed
     */
    public static String getStrWithZeros(int strLength) {
       
       String result = null;
       
       StringBuffer strBuff = new StringBuffer();
       
       for (int idx = 0; idx < strLength; idx++) {
          strBuff.append("0");
       }
       
       result = strBuff.toString(); 
       
       return result;
    }
    
    /**
     * Method definition, to get XSL stylesheet root object, from
     * the supplied XSL stylesheet non-expression node.
     * 
     * @param expressionNode						An XSL stylesheet not-expression node
     * @return										An XSL stylesheet root object
     */
    public static StylesheetRoot getXslStylesheetRootFromXslElementRef(ExpressionNode expressionNode) {
       
    	StylesheetRoot result = null;

    	ExpressionNode stylesheetRootExprNode = null;
    	
    	while (expressionNode != null) {
    		stylesheetRootExprNode = expressionNode;
    		expressionNode = expressionNode.exprGetParent();                     
    	}

    	if (stylesheetRootExprNode instanceof Stylesheet) {
    		Stylesheet stylesheet = (Stylesheet)stylesheetRootExprNode;
    		result = stylesheet.getStylesheetRoot();    				
    	}    			
    	else {
    		try {
    		   result = (StylesheetRoot)stylesheetRootExprNode;
    		}
    		catch (Exception ex) {
    		   // No op	
    		}
    	}

    	return result;
    }
    
    /**
     * Method definition, to produce a random permutation for
     * the supplied xdm sequence.
     * 
     * @param rSeq                   An xdm sequence, supplied as an 
     *                               argument to this method.
     * @return                       Random permutation for the supplied 
     *                               xdm sequence.
     */
    public static XObject permute(ResultSequence rSeq)
    {
    	ResultSequence result = new ResultSequence();

    	int size1 = rSeq.size();
    	List<XObject> list1 = new ArrayList<XObject>();
    	
    	for (int idx = 0; idx < size1; idx++) {
    		list1.add(rSeq.item(idx));  
    	}

    	Collections.shuffle(list1);
    	
    	for (int idx = 0; idx < size1; idx++) {
    		result.add(list1.get(idx));  
    	}

    	return result; 
    }
    
    /**
     * Method definition, to check whether the supplied XPath node test 
     * expression if of XSL function type.
     * 
     * @param nodeTest						The supplied XPath node test expression
     * @return								Boolean value true or false
     */
    public static boolean isNodeTestExpressionFuntionType(NodeTest nodeTest) {

    	boolean result = false;

    	try {
    		String funcNameRef = nodeTest.getLocalName();
    		String funcNamespace = nodeTest.getNamespace();

    		ExpressionNode expressionNode = nodeTest.getExpressionOwner();
    		ExpressionNode stylesheetRootNode = null;
    		
    		while (expressionNode != null) {
    			stylesheetRootNode = expressionNode;
    			expressionNode = expressionNode.exprGetParent();                     
    		}

    		StylesheetRoot stylesheetRoot = (StylesheetRoot)stylesheetRootNode;

    		if (stylesheetRoot != null) {
    			TemplateList templateList = stylesheetRoot.getTemplateListComposed();  		  
    			XSL3FunctionService xslFunctionService = XSLFunctionBuilder.getXSLFunctionService();  		  
    			
    			if (xslFunctionService.isFuncArityWellFormed(funcNameRef)) {        	   
    				int hashCharIdx = funcNameRef.indexOf('#');
    				String funcNameRef2 = funcNameRef.substring(0, hashCharIdx);
    				int funcArity = Integer.valueOf(funcNameRef.substring(hashCharIdx + 1));        		   
    				ElemTemplate elemTemplate = templateList.getXslFunction(new QName(funcNamespace, funcNameRef2), funcArity);        		   
    				
    				if (elemTemplate != null) {
    					ElemFunction elemFunction = (ElemFunction)elemTemplate;
    					int xslFuncDefnParamCount = elemFunction.getArity();                      
    					String str = funcNameRef.substring(hashCharIdx + 1);
    					int funcRefParamCount = (Integer.valueOf(str)).intValue();
    					
    					if (funcRefParamCount == xslFuncDefnParamCount) {
    						result = true; 
    					}
    				}
    			}  		  
    		}
    	}
    	catch (Exception ex) {
    		// No op
    	}

    	return result;  	  
    }
    
    /**
     * Method definition, to get an XML namespace prefix table.
     * 
     * @param xctxt                   An XPath context objec
     * @return                        An XML namespace prefix table
     */
    public static List<XMLNSDecl> getXSLNsPrefixTable(XPathContext xctxt) {

    	List<XMLNSDecl> result = null;

    	PrefixResolver prefixResolver = xctxt.getNamespaceContext();
    	
    	if (prefixResolver == null) {
    	   prefixResolver = getXMLNsPrefixResolver(new HashMap<String, String>());
    	}
    	
    	if (prefixResolver instanceof ElemTemplateElement) {
    		ElemTemplateElement elemTemplateElement = (ElemTemplateElement)prefixResolver; 
    		result = (List<XMLNSDecl>)(elemTemplateElement.getPrefixTable());
    	}
    	else if (prefixResolver instanceof StylesheetHandler) {
    		StylesheetHandler stysheetHandler = (StylesheetHandler)prefixResolver;
    		Hashtable hashTable = stysheetHandler.getNamespaceUriTable();
    		Enumeration keysEnum = hashTable.keys();
    		result = new ArrayList<XMLNSDecl>();
    		
    		while (keysEnum.hasMoreElements()) {
    			String uri = (String)(keysEnum.nextElement());
    			String prefix = (String)(hashTable.get(uri));
    			XMLNSDecl xmlNSDecl = new XMLNSDecl(prefix, uri, false);
    			result.add(xmlNSDecl);
    		}
    	}
    	else if (prefixResolver instanceof PrefixResolverDefault) {
    		result = ((PrefixResolverDefault)prefixResolver).getPrefixTable(); 
    	}

    	return result;
    }
    
    /**
	 * Method definition, to normalize an xdm map key values.
	 * 
	 * An xdm map keys with types xs:untypedAtomic, xs:anyURI
	 * are normalized to xs:string values. XML namespace strings
	 * like 'a : b' (produced various times by Xalan-J, 
	 * XPath 3.1 parse) are normalized to 'a:b'.
	 * 
	 * A java.util.Map object returned by this method, is a clone
	 * of the supplied map with required modifications to map keys.
	 * 
	 * @param map1                       The supplied xdm native map
	 * @return                           An xdm normalized, native map
	 */
	public static Map<XObject,XObject> getNormalizedClonedMap(Map<XObject,XObject> map1) {
		
		Map<XObject,XObject> result = new HashMap<XObject,XObject>();
		
		Set<XObject> keySet1 = map1.keySet();
		Iterator<XObject> iter1 = keySet1.iterator();
		
		while (iter1.hasNext()) {
		   XObject key1 = iter1.next();
		   XObject value1 = map1.get(key1);
		   XObject newKey1 = null;
		   
		   if (key1 instanceof XString) {
			   String str1 = ((XString)key1).str();
			   str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);			   
			   newKey1 = new XSString(str1);
		   }
		   else if (key1 instanceof XSString) {
			  String str1 = ((XSString)key1).stringValue();
			  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
			  newKey1 = new XSString(str1);
		   }		   
		   else if (key1 instanceof XSUntypedAtomic) {
			  newKey1 = new XSString(((XSUntypedAtomic)key1).stringValue());			  
		   }
		   else if (key1 instanceof XSAnyURI) {
			  String str1 = ((XSAnyURI)key1).stringValue();
			  str1 = StringUtil.xmlNsSeparatorWhitespaceNormalization(str1);
			  newKey1 = new XSString(str1);
		   }
		   else {
			  newKey1 = key1;  
		   }
		   
		   result.put(newKey1, value1);
		}
		
		return result;
	}
	
	/**
	 * Method definition, to get the supplied XNumber object's
	 * normalized value, which could be with type xs:decimal,
	 * xs:double, xs:integer, or XNumber itself. 
	 * 
	 * @param xNumber                   The supplied XNumber object 
	 *                                  instance. 
	 * @return                          The supplied XNumber object 
	 *                                  instance's normalized value.
	 */
	public static XObject getXNumberNormalizedValue(XNumber xNumber) {

		XObject result = null;

		if (xNumber.getXsDecimal() != null) {
			result = xNumber.getXsDecimal();  
		}
		else if (xNumber.getXsDouble() != null) {
			result = xNumber.getXsDouble(); 
		}
		else if (xNumber.getXsInteger() != null) {
			result = xNumber.getXsInteger(); 
		}
		else {
		    result = xNumber; 
		}

		return result;
	}
    
    /**
     * Method definition, to check whether the supplied string
     * value argument, is one of XSL built-in namespace uri.
     * 
     * @param nsUri                      The supplied string value
     * @return                           Boolean true or false
     */
    public static boolean isXslBuiltInNamespace(String nsUri) {
    	
    	boolean result = false;
    	
    	if ((XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI).equals(nsUri)) {
    	   result = true;
    	}
    	else if ((XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI).equals(nsUri)) {
    	   result = true;
    	}
        else if ((XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI).equals(nsUri)) {
           result = true;
    	}
        else if ((XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI).equals(nsUri)) {
           result = true;
    	}
        else if ((Constants.S_XSLNAMESPACEURL).equals(nsUri)) {
        	result = true;
     	}
        else if ((XMLConstants.W3C_XML_SCHEMA_NS_URI).equals(nsUri)) {
        	result = true;
     	}
        else if ((Constants.XSL_ERROR_NAMESACE).equals(nsUri)) {
        	result = true;
     	}
    	
    	return result;
    }
    
    /**
     * Method definition, to get the size of the supplied
     * ResultSequence object instance.
     * 
     * @param rSeq					 The supplied ResultSequence object 
     *                               instance.
     * @return                       Size of the supplied ResultSequence
     *                               object instance. 
     */
    public static int getSequenceLength(ResultSequence rSeq) {    	
    	
    	int result = 0;
    	
    	int size1 = rSeq.size();
    	
    	for (int idx = 0; idx < size1; idx++) {
    	   XObject xObj = rSeq.item(idx);
    	   
    	   if (xObj instanceof XMLNodeCursorImpl) {
    		  int length1 = ((XMLNodeCursorImpl)xObj).getLength();
    		  
    		  result += length1;
    	   }
    	   else if (xObj instanceof ResultSequence) {
    		  int length1 = getSequenceLength((ResultSequence)xObj);
    		  
    		  result += length1;
    	   }
    	   else {
    		   result += 1; 
    	   }
    	}
    	
    	return result;
    }
    
    /**
     * Method definition, to get numerical sum from xdm sequence items.
     *  
     * @param resultSeq  				An xdm sequence object instance
     * @return           				The summation value
     */
    private static double sumResultSequence(ResultSequence resultSeq) {
       
       double sum = 0.0;
       
       int size1 = resultSeq.size();
       
       for (int idx = 0; idx < size1; idx++) {
          XObject xObj = resultSeq.item(idx);
          String str = null;
          
          if (xObj instanceof XSAnyType) {
             str = ((XSAnyType)xObj).stringValue();     
          }
          else {
             str = xObj.str();
          }
          if (str != null) {
             XString xStr = new XString(str);
             sum +=  xStr.toDouble();
          }
       }
       
       return sum;
    }
    
    /**
     * Method definition, to strip XML namespace nodes recursively
     * from the supplied XML dom element node.
     * 
     * @param elemNode					The supplied XML dom element node
     */
    private static void stripNsNodesFromXmlDocument(Element elemNode) {

 	   NamedNodeMap namedNodeMap = elemNode.getAttributes();

 	   int attrCount = namedNodeMap.getLength();
 	   
 	   for (int idx = 0; idx < attrCount; idx++) {
 		   Node node = namedNodeMap.item(idx);
 		   String nodeName = node.getNodeName();
 		   
 		   if (nodeName.startsWith(Constants.ATTRNAME_XMLNS) || (Constants.ATTRNAME_XMLNSDEF).equals(nodeName)) {
 			   elemNode.removeAttributeNode((Attr)node);
 			   NodeList nodeList = elemNode.getChildNodes();
 			   int nodeListLength = nodeList.getLength();
 			   
 			   for (int idx2 = 0; idx2 < nodeListLength; idx2++) {
 				   Node node2 = nodeList.item(idx2);
 				   
 				   if (node2.getNodeType() == Node.ELEMENT_NODE) {
 					   stripNsNodesFromXmlDocument((Element)node2); 
 				   }
 			   }
 		   }
 	   }
    }
    
    /**
     * Method definition, to construct XML namespace PrefixResolver
     * object for XPath expression evaluation.
     * 
     * @param nsMap					       java.util.Map object, having XML namespace 
     *                                     prefix and uri mappings. This map object may be
     *                                     empty.
     * 
     * @return                             PrefixResolver object instance
     */
    private static PrefixResolver getXMLNsPrefixResolver(Map<String, String> nsMap) {
    	
    	PrefixResolver result = null; 
    	
        System.setProperty(Constants.XML_DOCUMENT_BUILDER_FACTORY_KEY, Constants.XML_DOCUMENT_BUILDER_FACTORY_VALUE);
    	
        DocumentBuilderFactory documentBuilderFactory = DocumentBuilderFactory.newInstance();
    	documentBuilderFactory.setNamespaceAware(true);

    	DocumentBuilder documentBuilder = null;
    	
    	try {
    	   documentBuilder = documentBuilderFactory.newDocumentBuilder();
    	}
    	catch (Exception ex) {
    	   // No op	
    	}
    	
    	
    	Document document = documentBuilder.newDocument();
    	Element elem = document.createElement("elem1");
    	
    	elem.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, org.apache.xalan.templates.Constants.XMLNS_COLON + "fn", XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI);
    	elem.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, org.apache.xalan.templates.Constants.XMLNS_COLON + "math", XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI);
    	elem.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, org.apache.xalan.templates.Constants.XMLNS_COLON + "map", XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI);
    	elem.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, org.apache.xalan.templates.Constants.XMLNS_COLON + "array", XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI);
    	elem.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, org.apache.xalan.templates.Constants.XMLNS_COLON + "err", org.apache.xalan.templates.Constants.XSL_ERROR_NAMESACE);
    	elem.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, org.apache.xalan.templates.Constants.XMLNS_COLON + "xs", XMLConstants.W3C_XML_SCHEMA_NS_URI);
    	
    	if (nsMap.size() > 0) {
    	   Set<Entry<String, String>> mapEntrySet1 = nsMap.entrySet();
    	   Iterator<Entry<String, String>> iter1 = mapEntrySet1.iterator();
    	   
    	   while (iter1.hasNext()) {
    		  Entry<String, String> mapEntry1 = iter1.next();
    		  String prefix = mapEntry1.getKey();
    		  String uri = mapEntry1.getValue();
    		  
    		  elem.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, org.apache.xalan.templates.Constants.XMLNS_COLON + prefix, uri);
    	   }
    	}
    	
    	document.appendChild(elem);
    	
    	result = new PrefixResolverDefault(elem);
    	
    	return result;
    }
    
    /**
     * Method definition, to XSL transform the supplied xs:dateTime value
     * to XPath dynamic context's implicit timezone.
     * 
     * @param xsDateTime                          The supplied xs:dateTime value
     * @param xctxt                               An XPath context object
     * @return                                    The result xs:dateTime value 
     * @throws TransformerException
     */
    private static XObject adjustXsDateTimeToImplicitTimezone(XSDateTime xsDateTime, XPathContext xctxt) 
    		                                                                                           throws TransformerException {
    	
    	XObject result = null;

    	FuncAdjustDateTimeToTimezone funcAdjustDateTimeToTimezone = new FuncAdjustDateTimeToTimezone();
    	funcAdjustDateTimeToTimezone.setArg0(xsDateTime);

    	String tzStr = xctxt.getImplicitTimezoneStr();
    	String str1 = XSDuration.getXsDurationStringFromTzString(tzStr);
    	XSDuration xsDuration = XSDayTimeDuration.parseDayTimeDuration(str1);

    	try {
    		funcAdjustDateTimeToTimezone.setArg(xsDuration, 1);

    		result = funcAdjustDateTimeToTimezone.execute(xctxt); 
    	} 
    	catch (WrongNumberArgsException ex) {
    		// No op
    	}

    	return result;
	}
    
    /**
     * Method definition, to XSL transform the supplied xs:date value
     * to XPath dynamic context's implicit timezone.
     * 
     * @param xsDate                              The supplied xs:date value
     * @param xctxt                               An XPath context object
     * @return                                    The result xs:date value 
     * @throws TransformerException
     */
    private static XObject adjustXsDateToImplicitTimezone(XSDate xsDate, XPathContext xctxt) 
    		                                                                               throws TransformerException {
    	
    	XObject result = null;
    	
		FuncAdjustDateToTimezone funcAdjustDateToTimezone = new FuncAdjustDateToTimezone();
		funcAdjustDateToTimezone.setArg0(xsDate);

		String tzStr = xctxt.getImplicitTimezoneStr();
		String str1 = XSDuration.getXsDurationStringFromTzString(tzStr);
		XSDuration xsDuration = XSDayTimeDuration.parseDayTimeDuration(str1);

		try {
			funcAdjustDateToTimezone.setArg(xsDuration, 1);

			result = funcAdjustDateToTimezone.execute(xctxt); 
		} 
		catch (WrongNumberArgsException ex) {
			// No op
		}
		
		return result;
	}
    
    /**
     * Method definition, to XSL transform the supplied xs:time value
     * to XPath dynamic context's implicit timezone.
     * 
     * @param xsTime                              The supplied xs:time value
     * @param xctxt                               An XPath context object
     * @return                                    The result xs:time value 
     * @throws TransformerException
     */
    private static XObject adjustXsTimeToImplicitTimezone(XSTime xsTime, XPathContext xctxt) 
    		                                                                               throws TransformerException {
		
    	XObject result = null;
    	
    	FuncAdjustTimeToTimezone funcAdjustTimeToTimezone = new FuncAdjustTimeToTimezone();
		funcAdjustTimeToTimezone.setArg0(xsTime);

		String tzStr = xctxt.getImplicitTimezoneStr();
		String str1 = XSDuration.getXsDurationStringFromTzString(tzStr);
		XSDuration xsDuration = XSDayTimeDuration.parseDayTimeDuration(str1);

		try {
			funcAdjustTimeToTimezone.setArg(xsDuration, 1);

			result = funcAdjustTimeToTimezone.execute(xctxt); 
		} 
		catch (WrongNumberArgsException ex) {
			// No op
		}
		
		return result;
	}

}
