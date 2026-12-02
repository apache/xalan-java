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

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Vector;
import java.util.regex.Matcher;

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
import org.apache.xpath.XPathStaticContext;
import org.apache.xpath.XPathVisitor;
import org.apache.xpath.axes.LocPathIterator;
import org.apache.xpath.compiler.XPathParser;
import org.apache.xpath.functions.FuncQName;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XBoolean;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XObject;

import xml.xpath31.processor.types.XSBoolean;

/**
 * Class definition, to implement XPath 3.1 quantified 
 * expressions 'some', 'every'.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XPathQuantifiedExpr extends Expression {

    private static final long serialVersionUID = -3073535420126040669L;
    
    /**
     * Constant value, denoting XPath quantified expression 'some'.
     */
    public static final int SOME = 0;
    
    /**
     * Constant value, denoting XPath quantified expression 'every'.
     */
    public static final int EVERY = 1;
    
    /**
     * Class field, representing whether current XPath quantified expression 
     * evaluation is for quantified expression 'some' or every'. 
     */
    private int m_xpathQuantifier;
    
    /**
     * A java.util.List object supporting implementation of XPath quantified 
     * expression. 
     */
    private List<XPathForAndQuantifiedExprVarBinding> m_quantifiedExprVarBindingList = new 
                                                                                      ArrayList<XPathForAndQuantifiedExprVarBinding>();

    /**
     * This class field represents an XPath expression string, that 
     * occurs after XPath quantified expression's 'satisfies' keyword.  
     */
    private String m_xpathQuantifierTestStr = null;
    
    /**
     * Class field, that represent an XPath expression suffix string,
     * after an XPath quantified expression, which could possibly be null.
     * 
     * For e.g, an XPath expression string,
     * some $x in 1, $y in 2 satisfies 1, $x
     * 
     * is an XPath sequence constructor with following two components,
     * some $x in 1, $y in 2 satisfies 1
     * &
     * $x             where the value for this field shall be string, $x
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
        
    	XObject result = null;
        
        SourceLocator srcLocator = xctxt.getSAXLocator();
        
        final int sourceNode = xctxt.getCurrentNode(); 
        
        List<XMLNSDecl> prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);
        
        if (prefixTable != null) {
            m_xpathQuantifierTestStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(m_xpathQuantifierTestStr, prefixTable);
        }
        
        XPath quantifiedExprXPath = new XPath(m_xpathQuantifierTestStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
        
        quantifiedExprXPath.setIsConcreteExceptionProcessing(true);
        
        Expression expr1 = quantifiedExprXPath.getExpression();
        
        if (expr1 instanceof FuncQName) {
           throw new TransformerException("FORG0006 : An XPath effective boolean value, is not defined for XML schema type 'QName'.", srcLocator);
        }
        
        ResultSequence rSeq1 = null;
        
        try {
        	rSeq1 = getQuantifiedExpressionEvalResult(m_quantifiedExprVarBindingList.listIterator(), quantifiedExprXPath, xctxt);
        }
        finally {                	
        	int size1 = m_quantifiedExprVarBindingList.size();
        	
        	Map<QName,XObject> xpathVarMap = xctxt.getXPathVarMap();

        	for (int idx = 0; idx < size1; idx++) {
        		XPathForAndQuantifiedExprVarBinding xpathForAndQuantifiedExprVarBinding = m_quantifiedExprVarBindingList.get(idx);
        		String varName = xpathForAndQuantifiedExprVarBinding.getVarName();
        		
        		if (prefixTable != null) {
        		   varName = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(varName, prefixTable);
                }
        		
        		QName varQName = new QName(varName, xctxt.getNamespaceContext());
        		
        		xpathVarMap.remove(varQName);
        		m_xpathVarList.remove(varQName);
        	}
        }
        
        boolean isEvalResultOk = false;
        
        int size1 = rSeq1.size();
        
        for (int idx = 0; idx < size1; idx++) {
           XObject xObj = rSeq1.item(idx);
           XSBoolean xsBoolean = (XSBoolean)xObj;
           
           if (m_xpathQuantifier == SOME) {
              if (xsBoolean.value()) {
            	  isEvalResultOk = true;
            	  
            	  result = XBoolean.S_TRUE;                                  

            	  break;      
              }
           }
           else {
              if (!xsBoolean.value()) {
            	  isEvalResultOk = true;

            	  result = XBoolean.S_FALSE;

            	  break;     
              }   
           }
        }
        
        if (!isEvalResultOk) {
           if (m_xpathQuantifier == SOME) {
              result = XBoolean.S_FALSE;    
           }
           else {
              result = XBoolean.S_TRUE;    
           }
        }
        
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
    		
    		ResultSequence rSeq = new ResultSequence();
    		rSeq.add(result);
    		rSeq.add(xObj);
    		
    		return rSeq;
        }
        
        return result;
    }

    @Override
    public void fixupVariables(Vector vars, int globalsSize) {
       m_vars = (Vector)(vars.clone());
       m_globals_size = globalsSize;
    }

    @Override
    public boolean deepEquals(Expression expr) {
       return false;
    }   
    
    /**
     * This method, does the evaluations needed to determine the evaluation result 
     * of the XPath quantified expression, returned as an 'ResultSequence' object 
     * instance.
     */
    private ResultSequence getQuantifiedExpressionEvalResult(ListIterator listIter, 
                                                                     XPath quantifiedExprXPath, 
                                                                     XPathContext xctxt) throws TransformerException {
        ResultSequence resultSeq = new ResultSequence();
        
        SourceLocator srcLocator = xctxt.getSAXLocator();
        
        int sourceNode = xctxt.getContextNode();
        
        List<XMLNSDecl> prefixTable = XslTransformEvaluationHelper.getXSLNsPrefixTable(xctxt);
        
        if (listIter.hasNext()) {           
           XPathForAndQuantifiedExprVarBinding quantifiedExprVarBinding = (XPathForAndQuantifiedExprVarBinding)listIter.next();            
            
           // Evaluate the current, variable binding xpath expression
           
           String varName = quantifiedExprVarBinding.getVarName();
           varName = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(varName, prefixTable);
           
           QName varQName = new QName(varName, xctxt.getNamespaceContext());
           
           String varBindingXPathStr = quantifiedExprVarBinding.getXPathExprStr();                      
           
           if (prefixTable != null) {
               varBindingXPathStr = XslTransformEvaluationHelper.replaceXmlNsUrisWithPrefixesXPathStr(
                                                                                        varBindingXPathStr, prefixTable);
           }
           
           ResultSequence resultSeq2 = new ResultSequence();
           
           int idx2 = varBindingXPathStr.lastIndexOf('/');
           boolean isProcessed = false;
           
           if (idx2 != -1) {
        	  String xpathPrefixStr = varBindingXPathStr.substring(0, idx2);
        	  String xpathSuffixStr = varBindingXPathStr.substring(idx2 + 1);
         	  
        	  if (!(xpathPrefixStr.endsWith(XPathStaticContext.XPATH_BUILT_IN_FUNCS_NS_URI) || 
																	         			      xpathPrefixStr.endsWith(XPathStaticContext.XPATH_BUILT_IN_MATH_FUNCS_NS_URI) ||
																	         			      xpathPrefixStr.endsWith(XPathStaticContext.XPATH_BUILT_IN_MAP_FUNCS_NS_URI) ||
																	         			      xpathPrefixStr.endsWith(XPathStaticContext.XPATH_BUILT_IN_ARRAY_FUNCS_NS_URI))) {         		 
        		  // A simple function call regex pattern
        		  java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(".*\\(.*\\)");
       		      
        		  Matcher matcher = pattern.matcher(xpathSuffixStr);
        		  
        		  if (!XPathParser.isStrHasXPathAxisNamePrefix(xpathSuffixStr) && matcher.matches()) {    		  
       		    	XPath xpathPrefixObj = new XPath(xpathPrefixStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
       		    	
       		    	if (m_vars != null) {
       		    		if (!m_xpathVarList.contains(varQName)) {
             			   m_xpathVarList.add(varQName);
             		    }
       		    		
       		    		xpathPrefixObj.fixupVariables(m_vars, m_globals_size);
       		        }
       		    	
       		    	XObject xpathPrefixResult = xpathPrefixObj.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
       		    	
       		    	XPath xpathSuffixObj = new XPath(xpathSuffixStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
       		    	
       		    	if (xpathPrefixResult instanceof XMLNodeCursorImpl) {
       		    	   isProcessed = true;
       		    	   
       		    	   XMLNodeCursorImpl xmlNodeCursorImpl = (XMLNodeCursorImpl)xpathPrefixResult;
       		    	   
       		    	   DTMCursorIterator dtmCursorIterator = xmlNodeCursorImpl.iter();
       		    	   
       		    	   int nextNode = DTM.NULL;
       		    	   
       		    	   while ((nextNode = dtmCursorIterator.nextNode()) != DTM.NULL) {
       		    		   XObject xpathSuffixResult = null;
       		    		   
       		    		   try {
       		    			  xctxt.pushCurrentNode(nextNode);
       		    		      
       		    			  xpathSuffixResult = xpathSuffixObj.execute(xctxt, nextNode, xctxt.getNamespaceContext());
       		    		   }
       		    		   finally {
       		    			  xctxt.popCurrentNode(); 
       		    		   }
       		    		   
       		    		   resultSeq2.add(xpathSuffixResult);
       		    	   }
       		    	}
       		     } 
         	  }  
           }

           if (!isProcessed) {
        	   XPath varBindingXPath = new XPath(varBindingXPathStr, srcLocator, xctxt.getNamespaceContext(), XPath.SELECT, null);
        	   
        	   if (m_vars != null) {
        		   if (!m_xpathVarList.contains(varQName)) {
        			   m_xpathVarList.add(varQName);
        		   }
        		   
        		   varBindingXPath.fixupVariables(m_vars, m_globals_size);
        	   }
        	   
        	   Expression exr1 = varBindingXPath.getExpression();
        	   
        	   if (exr1 instanceof LocPathIterator) {
        		  if ((sourceNode == DTM.NULL) && (xctxt.getXPath3ContextItem() == null)) {
        			 throw new TransformerException("XPDY0002 : An XPath context item is absent.", srcLocator);  
        		  }
        	   }

        	   XObject xsObj = varBindingXPath.execute(xctxt, sourceNode, xctxt.getNamespaceContext());        	    

        	   if (xsObj instanceof XMLNodeCursorImpl) {
        		   XMLNodeCursorImpl xsObjNodeSet = (XMLNodeCursorImpl)xsObj;
        		   DTMCursorIterator dtmIter = xsObjNodeSet.iterRaw();                              

        		   int nextNode = DTM.NULL;

        		   while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {       
        			   XMLNodeCursorImpl singletonXPathNode = new XMLNodeCursorImpl(nextNode, xctxt);
        			   resultSeq2.add(singletonXPathNode);
        		   }
        	   }
        	   else if (xsObj instanceof ResultSequence) {               
        		   resultSeq2 = (ResultSequence)xsObj;
        	   }
        	   else {
        		   resultSeq2.add(xsObj);
        	   }

        	   if (resultSeq2.size() == 0) {
        		   listIter.previous();

        		   return resultSeq;    
        	   }
           }
           
           Map<QName, XObject> quantifiedExprVarBindingMap = xctxt.getXPathVarMap();
           
           /**
            * For each xdm item within sequence object 'resultSeq2' (which is the
            * result of xpath variable binding expression's evaluation), associate 
            * an XPath quantifier expression's binding variable in turn to that 
            * item.
            */
           
           int size2 = resultSeq2.size();
           
           for (int idx = 0; idx < size2; idx++) {
               XObject xdmItem = resultSeq2.item(idx);
                             
               quantifiedExprVarBindingMap.put(varQName, xdmItem);
               
               ResultSequence rSeq = getQuantifiedExpressionEvalResult(listIter, quantifiedExprXPath, xctxt);
               
               // Append xdm items from sequence 'rSeq', to the result sequence object 'resultSeq'
               
               int size = rSeq.size();
               
               for (int idx1 = 0; idx1 < size; idx1++) {
                  resultSeq.add(rSeq.item(idx1));    
               }
           }
           
           listIter.previous();
           
           return resultSeq;
        }
        else {        	
        	/**
        	 * Here we evaluate, an XPath quantified expression's 'satisfies' clause.
        	 * The XPath quantified expression's 'satisfies' clause is typically evaluated 
        	 * multiple times depending upon, how may XPath quantified expression iterations 
        	 * are there.
        	 */
            
            if (m_vars != null) {              
               quantifiedExprXPath.fixupVariables(m_vars, m_globals_size);
            }
            
            ResultSequence satisfiesClauseEvalResult = new ResultSequence();
            
            try {
               XObject quantifiedTestExprValue = quantifiedExprXPath.execute(xctxt, sourceNode, xctxt.getNamespaceContext());
               
               satisfiesClauseEvalResult.add(new XSBoolean(quantifiedTestExprValue.bool()));
            }
            catch (TransformerException ex) {                                           
               throw ex;
            }                        
            
            return satisfiesClauseEvalResult; 
        }
    }
    
    @Override
    public void callVisitors(ExpressionOwner owner, XPathVisitor visitor) {
       // no op
    }
    
    public int getCurrentXPathQuantifier() {
        return m_xpathQuantifier;
    }

    public void setCurrentXPathQuantifier(int fCurrentXPathQuantifier) {
        this.m_xpathQuantifier = fCurrentXPathQuantifier;
    }

    public List<XPathForAndQuantifiedExprVarBinding> getQuantifiedExprVarBindingList() {
        return m_quantifiedExprVarBindingList;
    }

    public void setQuantifiedExprVarBindingList(List<XPathForAndQuantifiedExprVarBinding> 
                                                                      fQuantifiedExprVarBindingList) {
        this.m_quantifiedExprVarBindingList = fQuantifiedExprVarBindingList;
    }

    public String getXPathQuantifierTestStr() {
        return m_xpathQuantifierTestStr;
    }

    public void setXPathQuantifierTestStr(String xpathQuantifierTestStr) {
        this.m_xpathQuantifierTestStr = xpathQuantifierTestStr;
    }
    
    public String getXPathExprSuffixStr() {
    	return m_xpathExprSuffixStr;
    }

	public void setXPathExprSuffixStr(String str1) {
		this.m_xpathExprSuffixStr = str1;		
	}

}
