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

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Vector;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xalan.templates.XMLNSDecl;
import org.apache.xalan.xslt.util.XslTransformEvaluationHelper;
import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xml.utils.QName;
import org.apache.xpath.Expression;
import org.apache.xpath.ExpressionOwner;
import org.apache.xpath.XPath;
import org.apache.xpath.XPathContext;
import org.apache.xpath.XPathVisitor;
import org.apache.xpath.axes.LocPathIterator;
import org.apache.xpath.functions.Function;
import org.apache.xpath.functions.XPathDynamicFunctionCall;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XObject;

import xml.xpath31.processor.types.XSInteger;
import xml.xpath31.processor.types.XSString;

/**
 * Class definition, to implement an XPath 3.1 expression 'for'.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XPathForExpr extends Expression {
    
    private static final long serialVersionUID = -7289739978026057248L;

    /**
     * An XPath 3.1 'for' expression's variable binding list.
     */
    private List<XPathForAndQuantifiedExprVarBinding> m_forExprVarBindingList = new ArrayList<XPathForAndQuantifiedExprVarBinding>();
    
    /**
     * An XPath 3.1 'for' expression's 'return' clause, XPath expression string.
     */
    private String m_returnExprXPathStr = null;
    
    /**
     * Class field, that represent an XPath expression suffix string,
     * after an XPath 'for' expression, which could possibly be null.
     * 
     * For e.g, an XPath expression string,
     * for $x in 1, $y in 2 return 1, $x
     * 
     * is an XPath sequence constructor with following two components,
     * for $x in 1, $y in 2 return 1
     * &
     * $x
     */
    private String m_xpathExprSuffixStr = null;
    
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
    
    
    @Override
    public XObject execute(XPathContext xctxt) throws TransformerException {
       
    	ResultSequence result = new ResultSequence();

    	SourceLocator srcLocator = xctxt.getSAXLocator();
    	
    	final int sourceNode = xctxt.getCurrentNode();
    	
    	List<QName> xpathForVarNameList = new ArrayList<QName>();

    	try {
    		List<XMLNSDecl> prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);

    		if (prefixTable != null) {
    			m_returnExprXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_returnExprXPathStr, 
    																													prefixTable);
    		}

    		XPath returnExprXPath = new XPath(m_returnExprXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);

    		int size1 = m_forExprVarBindingList.size();
    		
    		for (int idx = 0; idx < size1; idx++) {
    			XPathForAndQuantifiedExprVarBinding varBinding = (XPathForAndQuantifiedExprVarBinding)(m_forExprVarBindingList.get(idx));
    			
    			String varName = varBinding.getVarName();    			
    			varName = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(varName, prefixTable);
    			
    			QName varQName = new QName(varName, xctxt.getNamespaceContext());
    			
    			m_xpathVarList.add(varQName);
    			
    			xpathForVarNameList.add(varQName);
    		}
    		
    		if (m_vars != null) {
    		   returnExprXPath.fixupVariables(m_vars, m_globals_size);
    		}

    		ResultSequence resultSeq = getForExpressionEvalResult(m_forExprVarBindingList.listIterator(), 
    																									returnExprXPath, xctxt, prefixTable);       

    		if (m_xpathExprSuffixStr != null) {
    			if (prefixTable != null) {
    				m_xpathExprSuffixStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_xpathExprSuffixStr, 
        																													     prefixTable);
        		}

        		XPath xpathExprSuffix = new XPath(m_xpathExprSuffixStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
        		
        		if (m_vars != null) {
        		   xpathExprSuffix.fixupVariables(m_vars, m_globals_size);
         		}
        		
        		XObject xObj = xpathExprSuffix.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
        		
        		resultSeq.add(xObj);
    		}
    		
    		/**
    		 * An xdm sequence object 'resultSeq', may have items that are themselves sequence
    		 * objects. We need to expand such nested sequence objects, to get a final sequence
    		 * none of whose items are sequence with cardinality greater than one.
    		 */
    		
    		XslTransformEvaluationHelper.expandResultSequence(resultSeq, result);
        }
        finally {
        	int size1 = xpathForVarNameList.size();
        	
        	for (int idx = 0; idx < size1; idx++) {
        	   QName qName = xpathForVarNameList.get(idx);
        	   m_xpathVarList.remove(qName);
        	}
        }

    	return result; 
    }
    
    /**
     * Method definition, to do XPath 'for' expression evaluation.
     * 
     * @param listIter							         List iterator object for the, XPath 'for' 
     *                                                   expression's variable bindings.
     * @param returnExprXPath                            An XPath object, for XPath 'for' expression's
     *                                                   return expression.
     * @param xctxt                                      An XPathContext object
     * @param prefixTable                                XML namespace prefix table object instance
     * @return                                           ResultSequence object, representing XPath 'for' 
     *                                                   expression's result.
     * @throws TransformerException
     */
    private ResultSequence getForExpressionEvalResult(ListIterator listIter, 
                                                                     XPath returnExprXPath, 
                                                                     XPathContext xctxt, List<XMLNSDecl> prefixTable) throws TransformerException {
        ResultSequence result = new ResultSequence();
        
        SourceLocator srcLocator = xctxt.getSAXLocator();
        
        final int contextNode = xctxt.getContextNode();
        
        if (listIter.hasNext()) {           
           XPathForAndQuantifiedExprVarBinding forExprVarBinding = (XPathForAndQuantifiedExprVarBinding)listIter.next();            
            
           // Evaluate the XPath 'for' expression's, variable binding 
           // XPath expression.
           
           String varName = forExprVarBinding.getVarName();
           String varBindingXPathStr = forExprVarBinding.getXPathExprStr();
           
           varName = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(varName, prefixTable); 
           
           QName varQName = new QName(varName, xctxt.getNamespaceContext());
           
           if (prefixTable != null) {
              varBindingXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(
                                                                                            varBindingXPathStr, prefixTable);
           }                     
           
           // Replace XPath expression string like .a$b to, 
           // form as . a $b
           
           int indexPeriod = varBindingXPathStr.indexOf('.');
           int size1 = varBindingXPathStr.length();
           
           if (indexPeriod > 0) {
        	   String str1 = varBindingXPathStr.substring(0, indexPeriod + 1);
        	   
        	   if (size1 > (indexPeriod + 1)) {
        		   String str2 = varBindingXPathStr.substring(indexPeriod + 1);
        		   int idx$ = str2.indexOf('$');
        		   
        		   if (idx$ > 0) {
        			   String str3 = str2.substring(0, idx$);
        			   String str4 = str2.substring(idx$);
        			   str2 = str3 + " " + str4;
        			   varBindingXPathStr = str1 + " " + str2;
        		   }
        	   }
           }
           
           XPath varBindingXPath = new XPath(varBindingXPathStr, srcLocator, xctxt.getNamespaceContext(), 
                                                                                                 XPath.SELECT, null, xctxt.getFunctionTable());                                 
           m_xpathVarList.add(varQName);
           
           if (m_vars != null) {               
              varBindingXPath.fixupVariables(m_vars, m_globals_size);
           }
           
           Expression xpathExpr = varBindingXPath.getExpression();
           
           ResultSequence resultSeq2 = new ResultSequence();           
           
           try {
        	   if (xpathExpr instanceof LocPathIterator) {
        		   LocPathIterator locPathIterator = (LocPathIterator)xpathExpr;          

        		   DTMCursorIterator dtmIter = null;                     
        		   
        		   try {
        			   dtmIter = locPathIterator.asIterator(xctxt, contextNode);
        		   }
        		   catch (Exception ex) {
        			   // No op
        		   }

        		   if (dtmIter != null) {
        			   Function func = locPathIterator.getFuncExpr();
        			   XPathDynamicFunctionCall dfc = locPathIterator.getDynamicFuncCallExpr();

        			   if (func != null) {            		   
        				   int nextNode = DTM.NULL;
        				   
        				   while ((nextNode = dtmIter.nextNode()) != DTM.NULL)
        				   {
        					   XMLNodeCursorImpl xdmNodeObj = new XMLNodeCursorImpl(nextNode, xctxt);
        					   
        					   // Evaluate an XPath expression like /a/b/funcCall(..).
        					   // Find one result item for a sequence of items.
        					   
        					   XObject evalResult = evaluateXPathSuffixFunction(xctxt, srcLocator, func, xdmNodeObj);
        					   resultSeq2.add(evalResult);
        				   }
        			   }
        			   else if (dfc != null) {            		   
        				   int nextNode = DTM.NULL;
        				   
        				   while ((nextNode = dtmIter.nextNode()) != DTM.NULL)
        				   {
        					   XMLNodeCursorImpl xdmNodeObj = new XMLNodeCursorImpl(nextNode, xctxt);
        					   
        					   // Evaluate an XPath expression like /a/b/$funcCall(..).
        					   // Find one result item for a sequence of items.
        					   
        					   XObject evalResult = evaluateXPathSuffixDfc(xctxt, dfc, xdmNodeObj);
        					   resultSeq2.add(evalResult);
        				   }
        			   }
        			   else {
        				   int nextNode = DTM.NULL;
        				   
        				   while ((nextNode = dtmIter.nextNode()) != DTM.NULL)
        				   {
        					   XMLNodeCursorImpl singletonXPathNode = new XMLNodeCursorImpl(nextNode, xctxt);            			   
        					   resultSeq2.add(singletonXPathNode);
        				   } 
        			   }
        		   }
        		   else {
        			   XObject xsObj = varBindingXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());

        			   if (xsObj instanceof XMLNodeCursorImpl) {
        				   XMLNodeCursorImpl nodeSet = (XMLNodeCursorImpl)xsObj;
        				   dtmIter = nodeSet.iterRaw();

        				   int nextNode = DTM.NULL;                              
        				   
        				   while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {       
        					   XMLNodeCursorImpl node = new XMLNodeCursorImpl(nextNode, xctxt);
        					   resultSeq2.add(node);
        				   }
        			   }
        			   else if (xsObj instanceof ResultSequence) {
        				   ResultSequence rSeq = (ResultSequence)xsObj;
        				   int rSeqSize = rSeq.size();
        				   
        				   for (int idx = 0; idx < rSeqSize; idx++) {
        					   resultSeq2.add(rSeq.item(idx)); 
        				   }
        			   }
        			   else {
        				   resultSeq2.add(xsObj);
        			   }
        		   }
        	   }
        	   else {
        		   XObject xsObj = varBindingXPath.execute(xctxt, contextNode, xctxt.getNamespaceContext());

        		   if (xsObj instanceof XMLNodeCursorImpl) {
        			   XMLNodeCursorImpl nodeSet = (XMLNodeCursorImpl)xsObj;
        			   DTMCursorIterator dtmIter = nodeSet.iterRaw();

        			   int nextNode = DTM.NULL;                          
        			   
        			   while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {       
        				   XMLNodeCursorImpl node = new XMLNodeCursorImpl(nextNode, xctxt);
        				   resultSeq2.add(node);
        			   }
        		   }
        		   else if (xsObj instanceof ResultSequence) {
        			   ResultSequence rSeq = (ResultSequence)xsObj;
        			   
        			   if (rSeq.isSequenceExpanded()) {
        				   int rSeqSize = rSeq.size();

        				   for (int idx = 0; idx < rSeqSize; idx++) {
        					   resultSeq2.add(rSeq.item(idx)); 
        				   }
        			   }
        			   else {
        				   // An xdm unexpanded sequence, is produced by 
        				   // XPath 3.1 operator "to".
        				   
        				   XSInteger xsInteger1 = (XSInteger)(rSeq.item(0));
        				   XSInteger xsInteger2 = (XSInteger)(rSeq.item(1));
        				   
        				   BigInteger bigInt1 = xsInteger1.intValue();
        				   BigInteger bigInt2 = xsInteger2.intValue();        				   
        				   
        				   for (BigInteger idx = bigInt1; idx.compareTo(bigInt2) <= 0 ;        						                                                    ) {
        				      XSInteger xsInteger_a = new XSInteger(idx);
        				      resultSeq2.add(xsInteger_a);
        				      
        				      idx = idx.add(BigInteger.valueOf(1));
        				   }
        			   }
        		   }
        		   else {
        			   resultSeq2.add(xsObj);
        		   }
        	   }
           }
           finally {
        	   m_xpathVarList.remove(varQName);
           }
           
           if (resultSeq2.size() == 0) {
               listIter.previous();
               
               return result;    
           }
           
           Map<QName, XObject> forExprVarBindingMap = xctxt.getXPathVarMap();
           
           /**
            * For each xdm item within sequence object 'xsObjResultSeq' (which is the
            * result of variable binding xpath expression's evaluation), bind the 'for'
            * expression's binding variable in turn to that item.
            */
           
           int rSeqSize = resultSeq2.size();           
           
           for (int idx = 0; idx < rSeqSize; idx++) {
               XObject xdmItem = resultSeq2.item(idx);
                             
               forExprVarBindingMap.put(varQName, xdmItem);
               
               ResultSequence rSeq = getForExpressionEvalResult(listIter, returnExprXPath, xctxt, prefixTable);
               
               // Append xdm items of sequence 'rSeq', to the final 
               // sequence object 'resultSeq'.
               int rSeqSize2 = rSeq.size();
               
               for (int idx1 = 0; idx1 < rSeqSize2; idx1++) {
                  XObject xObj = rSeq.item(idx1);
                  result.add(xObj);    
               }
           }
           
           if (rSeqSize > 0) {
        	   forExprVarBindingMap.remove(varQName);  
           }
           
           listIter.previous();
           
           return result;
        }
        else {
        	/**
        	 * Evaluate the XPath 'for' expression's 'return' clause. The XPath 'for'
        	 * expression's 'return' clause may be evaluated multiple times depending
        	 * upon, how may 'for' expression iterations are there.
        	 */            
            
            ResultSequence returnExprResultSet = new ResultSequence();
            
            XObject retExprResultVal = returnExprXPath.execute(xctxt, contextNode, 
                                                                        xctxt.getNamespaceContext());
            
            if (retExprResultVal instanceof XMLNodeCursorImpl) { 
               XMLNodeCursorImpl xNodeSet = (XMLNodeCursorImpl)retExprResultVal;
               
               DTMCursorIterator dtmIter = xNodeSet.iterRaw();               
               
               int nextNode = DTM.NULL;
               
               while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {       
                  XMLNodeCursorImpl nodeSetItem = new XMLNodeCursorImpl(nextNode, xctxt);
                  
                  if (nodeSetItem.isTransformedAtomicValue()) {
                	  String strValue = nodeSetItem.str();
                	  returnExprResultSet.add(new XSString(strValue));
                	  nodeSetItem.setIsTransformedAtomicValue(false);
                  }
                  else {
                      returnExprResultSet.add(nodeSetItem);
                  }
               }
            }
            else if (retExprResultVal instanceof ResultSequence) {
                ResultSequence rSeq = (ResultSequence)retExprResultVal;
                int rSeqSize = rSeq.size();
                
                for (int idx = 0; idx < rSeqSize; idx++) {
                    returnExprResultSet.add(rSeq.item(idx)); 
                } 
            }
            else {
                returnExprResultSet.add(retExprResultVal);
            }
            
            return returnExprResultSet; 
        }
    }
    
    @Override
    public void fixupVariables(Vector vars, int globalsSize) {
    	m_vars = (Vector)(vars.clone());
    	m_globals_size = globalsSize; 
    }
    
    @Override
    public void callVisitors(ExpressionOwner owner, XPathVisitor visitor) {
       // No op
    }
    
    @Override
    public boolean deepEquals(Expression expr) {        
    	return false;
    }

    public List<XPathForAndQuantifiedExprVarBinding> getForExprVarBindingList() {
    	return m_forExprVarBindingList;
    }

    public void setForExprVarBindingList(List<XPathForAndQuantifiedExprVarBinding> forExprVarBindingList) {
    	this.m_forExprVarBindingList = forExprVarBindingList;
    }

    public String getReturnExprXPathStr() {
    	return m_returnExprXPathStr;
    }

    public void setReturnExprXPathStr(String returnExprXPathStr) {
    	this.m_returnExprXPathStr = returnExprXPathStr;
    }
    
    public String getXPathExprSuffixStr() {
    	return m_xpathExprSuffixStr;
    }

	public void setXPathExprSuffixStr(String str1) {
		this.m_xpathExprSuffixStr = str1;		
	}

}
