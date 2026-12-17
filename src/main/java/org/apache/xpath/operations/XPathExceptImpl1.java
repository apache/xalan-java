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
package org.apache.xpath.operations;

import java.util.ArrayList;
import java.util.List;

import javax.xml.transform.SourceLocator;
import javax.xml.transform.TransformerException;

import org.apache.xml.dtm.DTM;
import org.apache.xml.dtm.DTMCursorIterator;
import org.apache.xpath.XPathContext;
import org.apache.xpath.objects.ResultSequence;
import org.apache.xpath.objects.XMLNodeCursorImpl;
import org.apache.xpath.objects.XObject;

/**
 * Class definition, to implement XPath 3.1 operator 'except'.
 * 
 * An XPath 3.1 operator 'except', represents set difference 
 * between two xdm node sets, by node identity.
 * 
 * @author Mukul Gandhi <mukulg@apache.org>
 * 
 * @xsl.usage advanced
 */
public class XPathExceptImpl1 extends XPathOperator
{
    
  private static final long serialVersionUID = 4245891832019437588L;

  /**
   * Method definition, to find result of XPath 3.1 operator 
   * 'except'.
   *  
   * @throws javax.xml.transform.TransformerException
   */
  public XObject execute(XPathContext xctxt) throws javax.xml.transform.TransformerException 
  {

	XObject result = null;
	
	SourceLocator srcLocator = xctxt.getSAXLocator();
	
    XObject expr1 = m_left.execute(xctxt);
    
    XObject expr2 = m_right.execute(xctxt);
    
    if ((expr1 instanceof XMLNodeCursorImpl) && (expr2 instanceof XMLNodeCursorImpl)) {
    	DTMCursorIterator dtmcursorIterator1 = ((XMLNodeCursorImpl)expr1).iter();
        
    	int nextNode = DTM.NULL;
        
        List<Integer> nodeHandleList1 = new ArrayList<Integer>();
        
        while ((nextNode = dtmcursorIterator1.nextNode()) != DTM.NULL) {
        	nodeHandleList1.add(Integer.valueOf(nextNode)); 
        }
        
        DTMCursorIterator dtmcursorIterator2 = ((XMLNodeCursorImpl)expr2).iter();
        
        List<Integer> nodeHandleList2 = new ArrayList<Integer>();
        
        while ((nextNode = dtmcursorIterator2.nextNode()) != DTM.NULL) {
        	nodeHandleList2.add(Integer.valueOf(nextNode)); 
        }

		nodeHandleList1.removeAll(nodeHandleList2);
		
		nodeHandleList1.sort(null);
		
		result = new XMLNodeCursorImpl(nodeHandleList1, xctxt);
    }
    else if ((expr1 instanceof ResultSequence) && (expr2 instanceof ResultSequence)) {
    	ResultSequence rSeq1 = (ResultSequence)expr1;
    	ResultSequence rSeq2 = (ResultSequence)expr2;
    	
    	List<Integer> nodeHandleList1 = new ArrayList<Integer>();
    	List<Integer> nodeHandleList2 = new ArrayList<Integer>();
    	
    	int size1 = rSeq1.size();
    	
    	for (int idx = 0; idx < size1; idx++) {
    	   XObject xObj = rSeq1.item(idx);
    	   
    	   if (xObj instanceof XMLNodeCursorImpl) {
    		  int nodeDtmHandle = ((XMLNodeCursorImpl)xObj).nextNode();
    		  
    		  nodeHandleList1.add(Integer.valueOf(nodeDtmHandle));
    	   }
    	   else {
    		  throw new TransformerException("XPTY0004 : An XPath 3.1 operator 'except' first operand "
                                                                                                      + "contains an item that is not a node.", srcLocator);
    	   }
    	}
    	
    	int size2 = rSeq2.size();
    	
    	for (int idx = 0; idx < size2; idx++) {
     	   XObject xObj = rSeq2.item(idx);
     	   
     	   if (xObj instanceof XMLNodeCursorImpl) {
     		  int nodeDtmHandle = ((XMLNodeCursorImpl)xObj).nextNode();
     		  
     		  nodeHandleList2.add(Integer.valueOf(nodeDtmHandle));
     	   }
     	   else {
     		  throw new TransformerException("XPTY0004 : An XPath 3.1 operator 'except' second operand "
                                                                                                       + "contains an item that is not a node.", srcLocator);
     	   }
     	}
    	
        nodeHandleList1.removeAll(nodeHandleList2);
		
		nodeHandleList1.sort(null);
		result = new XMLNodeCursorImpl(nodeHandleList1, xctxt);
    }
    else if ((expr1 instanceof XMLNodeCursorImpl) && (expr2 instanceof ResultSequence)) {    	
    	DTMCursorIterator dtmIter = ((XMLNodeCursorImpl)expr1).iterRaw();
    	
    	int nextNode = DTM.NULL;
        
    	List<Integer> nodeHandleList1 = new ArrayList<Integer>();
        
    	while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {
           nodeHandleList1.add(Integer.valueOf(nextNode)); 
        }
    	
        ResultSequence seq2 = (ResultSequence)expr2;
        List<Integer> nodeHandleList2 = new ArrayList<Integer>();
        
        int size2 = seq2.size();
        
    	for (int idx = 0; idx < size2; idx++) {
     	   XObject xObj = seq2.item(idx);
     	   
     	   if (xObj instanceof XMLNodeCursorImpl) {
     		  int nodeDtmHandle = ((XMLNodeCursorImpl)xObj).nextNode();
     		  
     		  nodeHandleList2.add(Integer.valueOf(nodeDtmHandle));
     	   }
     	   else {
     		  throw new TransformerException("XPTY0004 : An XPath 3.1 operator 'except' second operand "
                                                                                                       + "contains an item that is not a node.", srcLocator);
     	   }
     	}
    	
        nodeHandleList1.removeAll(nodeHandleList2);
		
		nodeHandleList1.sort(null);
		
		result = new XMLNodeCursorImpl(nodeHandleList1, xctxt);
    }
    else if ((expr1 instanceof ResultSequence) && (expr2 instanceof XMLNodeCursorImpl)) {    	
        ResultSequence seq1 = (ResultSequence)expr1;
        List<Integer> nodeHandleList1 = new ArrayList<Integer>();
        
        int size1 = seq1.size();
        
    	for (int idx = 0; idx < size1; idx++) {
     	   XObject xObj = seq1.item(idx);
     	   
     	   if (xObj instanceof XMLNodeCursorImpl) {
     		  int nodeDtmHandle = ((XMLNodeCursorImpl)xObj).nextNode();     		  
     		  
     		  nodeHandleList1.add(Integer.valueOf(nodeDtmHandle));
     	   }
     	   else {
     		  throw new TransformerException("XPTY0004 : An XPath 3.1 operator 'except' first operand "
                                                                                                      + "contains an item that is not a node.", srcLocator);
     	   }
     	}
    	
    	DTMCursorIterator dtmIter = ((XMLNodeCursorImpl)expr2).iterRaw();
    	
    	int nextNode = DTM.NULL;
        
    	List<Integer> nodeHandleList2 = new ArrayList<Integer>();
        
        while ((nextNode = dtmIter.nextNode()) != DTM.NULL) {
        	nodeHandleList2.add(Integer.valueOf(nextNode)); 
        }
    	
        nodeHandleList1.removeAll(nodeHandleList2);
		
		nodeHandleList1.sort(null);
		
		result = new XMLNodeCursorImpl(nodeHandleList1, xctxt);
    }
    
    return result;

  }

}
