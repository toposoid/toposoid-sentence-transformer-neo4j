/*
 * Copyright (C) 2025  Linked Ideal LLC.[https://linked-ideal.com/]
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ideal.linked.toposoid.sentence.transformer.neo4j


import com.ideal.linked.toposoid.common.TransversalState
import com.ideal.linked.toposoid.knowledgebase.regist.model.{DocumentPageReference, Knowledge, KnowledgeForDocument, PropositionRelation}
import com.ideal.linked.toposoid.protocol.model.neo4j.Neo4jRecords
import com.ideal.linked.toposoid.protocol.model.parser.{KnowledgeForParser, KnowledgeSentenceSetForParser}
import com.ideal.linked.toposoid.sentence.transformer.neo4j.TestUtilsEx.getAnalyzedPropositionSet
import org.scalatest.{BeforeAndAfter, BeforeAndAfterAll}
import org.scalatest.flatspec.AnyFlatSpec
//import io.jvm.uuid.UUID
import play.api.libs.json.Json
import com.ideal.linked.common.DeploymentConverter.conf
import com.ideal.linked.toposoid.common.security.RsaUtils
import com.ideal.linked.toposoid.protocol.model.redis.KeyValueStoreInfo
import com.ideal.linked.toposoid.common.ToposoidUtils


class Sentence2Neo4jTransformerEnglishTest extends AnyFlatSpec with BeforeAndAfter with BeforeAndAfterAll {

  val apiToken = "hauApeYNdWgUg4Td0mT38d/TKx1hWX2QdbRc2kXPRi7iYIW9X+SmhnmivFuiPsLNOzaeIDPCpopZaMQE8JCkAA=="
  val transversalStateOnInitialState = TransversalState(userId="ossuser", username="guest", roleId=0, csrfToken = RsaUtils.encrypt("ossuser"+apiToken))
  val transversalState = TransversalState(userId="ossuser", username="guest", roleId=0, csrfToken = apiToken)
  val transversalStateStr = Json.toJson(transversalState).toString


  before {
    TestUtilsEx.deleteNeo4JAllData(transversalState)
  }

  override def beforeAll(): Unit = {
    val tokenInfo = KeyValueStoreInfo(identifier = transversalState.userId, key = "TOPOSOID_API_TOKEN", value = "")
    val responseJson = ToposoidUtils.callComponent(
      Json.toJson(tokenInfo).toString(),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_HOST"),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_PORT"),
      "getData",
      transversalStateOnInitialState)    
    TestUtilsEx.deleteNeo4JAllData(transversalState)
  }

  override def afterAll(): Unit = {
    TestUtilsEx.deleteNeo4JAllData(transversalState)
    val tokenInfo = KeyValueStoreInfo(identifier = transversalState.userId, key = "TOPOSOID_API_TOKEN", value = "")
    val responseJson = ToposoidUtils.callComponent(
      Json.toJson(tokenInfo).toString(),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_HOST"),
      conf.getString("TOPOSOID_IN_MEMORY_DB_WEB_PORT"),
      "removeData",
      transversalState)    
  }

  "The list of english sentences" should "be properly registered in the knowledge database and searchable." in {
    val knowledgeList = List(KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("That's life.", "en_US", "{}", false)), KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("Seeing is believing.", "en_US" ,"{}", false)))
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)
    val result: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode{surface:'That'})-[:LocalEdge]->(:ClaimNode{surface:"\\'s"})<-[:LocalEdge]-(:ClaimNode{surface:'life'}) RETURN x""", transversalState)
    assert(result.records.size == 1)
    val result2: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode{surface:'Seeing'})-[:LocalEdge]->(:ClaimNode{surface:'believing'})<-[:LocalEdge]-(:ClaimNode{surface:'is'}) RETURN x""", transversalState)
    assert(result2.records.size == 1)
    val result3: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MAtCH x = (:SynonymNode{nodeName:'lifespan'})-[:SynonymEdge]->(:ClaimNode{surface:'life'}) return x""", transversalState)
    assert(result3.records.size == 1)
    val result4: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:"That's life."}) RETURN x""", transversalState)
    assert(result4.records.size == 1)
    val result5: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:'Seeing is believing.'}) RETURN x""", transversalState)
    assert(result5.records.size == 1)
    val result6: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:"That's life."})-[*]-(:SemiGlobalClaimNode{sentence:'Seeing is believing.'}) RETURN x""", transversalState)
    assert(result6.records.size == 0)
    
  }

  "The list of multiple english sentences" should "be properly registered in the knowledge database and searchable." in {
    val knowledgeList = List(KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("That's life. Seeing is believing.", "en_US", "{}", false)))
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)
    
    val result: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode{surface:'That'})-[:LocalEdge]->(:ClaimNode{surface:"\\'s"})<-[:LocalEdge]-(:ClaimNode{surface:'life'}) RETURN x""",  transversalState)
    assert(result.records.size == 1)
    val result2:Neo4jRecords =TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode{surface:'Seeing'})-[:LocalEdge]->(:ClaimNode{surface:'believing'})<-[:LocalEdge]-(:ClaimNode{surface:'is'}) RETURN x""",  transversalState)
    assert(result2.records.size == 1)
    val result3: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:"That\\'s life. Seeing is believing."}) RETURN x""",  transversalState)
    assert(result3.records.size == 1)
  }
  
  "The List of english sentences including a premise" should "be properly registered in the knowledge database and searchable." in {
    val knowledgeList = List(KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("If you can dream it, you can do it.", "en_US", "{}", false)))
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)
    val result:Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode)-[*..]->(:ClaimNode{surface:'dream'})-[:LocalEdge]->(:ClaimNode{surface:'do'})<-[*..]-(:ClaimNode) RETURN x""",  transversalState)
    assert(result.records.size >= 1)
    val result2: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:'If you can dream it, you can do it.'}) RETURN x""",  transversalState)
    assert(result2.records.size == 1)

  }

  "The list of english sentences with json" should "be properly registered in the knowledge database and searchable." in {
    val knowledgeList = List(KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("That's life.", "en_US", """{"id":"Test"}""", false)), KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("Seeing is believing.", "en_US", """{"dummy":"!\"#$%&\'()"}""", false)))
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List(PropositionRelation("AND", 0,1)))
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)
    //val result: Neo4jRecords = TestUtils.executeQueryAndReturn("""MATCH x = (n:ClaimNode) WHERE n.extentText='{\"id\":\"Test\"}' return x""",  transversalState)
    //assert(result.records.size == 1)
    //val result2:Result =Neo4JAccessor.executeQueryAndReturn("""MATCH x = (n:ClaimNode) WHERE n.extentText=~'.*\"dummy\".*' return x""",  transversalState)
    //assert(result2.records.size == 1)
    val result3: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:"That\\'s life."})-[:SemiGlobalEdge{logicType:'AND'}]-(:SemiGlobalClaimNode{sentence:'Seeing is believing.'}) RETURN x""",  transversalState)
    assert(result3.records.size == 1)

  }

  "The short english sentence with json" should "be properly registered in the knowledge database and searchable." in {
    val knowledgeList = List(KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("nature", "en_US", """{"id":"Test"}""", false)), KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("nature", "en_US","""{"id":"Test2"}""", false)), KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("", "en_US","""{"id":"Test3"}""", false)))
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List(PropositionRelation("AND", 0,1)))
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)
    //val neo4jRecords1: Neo4jRecords = TestUtils.executeQueryAndReturn("""MATCH x = (n:ClaimNode) WHERE n.extentText='{\"id\":\"Test\"}' return x""",  transversalState)
    //assert(result.records.size == 1)
    //val result2:Result =Neo4JAccessor.executeQueryAndReturn("""MATCH x = (n:ClaimNode) WHERE n.extentText='{\"id\":\"Test2\"}' return x""",  transversalState)
    //assert(result2.records.size == 1)
    //val result3:Result =Neo4JAccessor.executeQueryAndReturn("""MATCH x = (n:ClaimNode) WHERE n.extentText='{\"id\":\"Test3\"}' return x""",  transversalState)
    //assert(!result3.records.size == 1)
    val result4: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:'nature'}) RETURN x""",  transversalState)
    assert(result4.records.size == 2)
    val result5: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:'nature'}) RETURN x""",  transversalState)
    assert(result5.records.size == 2)

  }

  "The Empty knowledge" should "not fail" in {
    val knowledgeSetForParser: KnowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], List.empty[KnowledgeForParser], List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSetForParser, transversalState), transversalState)
  }

  "The List of English Premises and empty Claims" should "be properly registered in the knowledge database and searchable." in {
    val propositionId = java.util.UUID.randomUUID().toString
    val knowledgeSetForParser: KnowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(
      List(KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("A's hair is not black.", "en_US", "{}", false)),
        KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("B's hair is not blonde", "en_US", "{}", false)),
        KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("C's hair is not black.", "en_US", "{}", false))),
      List(PropositionRelation("AND", 0, 1), PropositionRelation("OR", 1, 2)),
      List.empty[KnowledgeForParser], List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSetForParser, transversalState), transversalState)
    val result: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:PremiseNode{surface:'A'})-[*]->(:PremiseNode{surface:'is',isDenialWord:'true'})-[:LocalEdge{logicType:'AND'}]->(:PremiseNode{surface:'is',isDenialWord:'true'})<-[*]-(:PremiseNode{surface:'B'}) RETURN x""",  transversalState)
    assert(result.records.size == 1)
    val result2: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:PremiseNode{surface:'B'})-[*]->(:PremiseNode{surface:'is',isDenialWord:'true'})-[:LocalEdge{logicType:'OR'}]->(:PremiseNode{surface:'is',isDenialWord:'true'})<-[*]-(:PremiseNode{surface:'C'}) RETURN x""",  transversalState)
    assert(result2.records.size == 1)
    val result3: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalPremiseNode{sentence: "A\\'s hair is not black."})-[:SemiGlobalEdge{logicType:'AND'}]->(:SemiGlobalPremiseNode{sentence:"B\\'s hair is not blonde"})-[:SemiGlobalEdge{logicType:'OR'}]->(:SemiGlobalPremiseNode{sentence:"C\\'s hair is not black."}) RETURN x""",  transversalState)
    assert(result3.records.size == 1)

  }

  "The List of English Claims and empty Premises" should "be properly registered in the knowledge database and searchable." in {
    val propositionId = java.util.UUID.randomUUID().toString
    val knowledgeSetForParser: KnowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(
      List.empty[KnowledgeForParser], List.empty[PropositionRelation],
      List(KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("A's hair is not black.", "en_US", "{}", false)),
        KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("B's hair is not blonde", "en_US", "{}", false)),
        KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("C's hair is not black.", "en_US", "{}", false))),
      List(PropositionRelation("AND", 0, 1), PropositionRelation("OR", 1, 2))
    )
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSetForParser, transversalState), transversalState)
    val result: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode{surface:'A'})-[*]->(:ClaimNode{surface:'is',isDenialWord:'true'})-[:LocalEdge{logicType:'AND'}]->(:ClaimNode{surface:'is',isDenialWord:'true'})<-[*]-(:ClaimNode{surface:'B'}) RETURN x""",  transversalState)
    assert(result.records.size == 1)
    val result2:Neo4jRecords =TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode{surface:'B'})-[*]->(:ClaimNode{surface:'is',isDenialWord:'true'})-[:LocalEdge{logicType:'OR'}]->(:ClaimNode{surface:'is',isDenialWord:'true'})<-[*]-(:ClaimNode{surface:'C'}) RETURN x""",  transversalState)
    assert(result2.records.size == 1)
    val result3: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:"A\\'s hair is not black."})-[:SemiGlobalEdge{logicType:'AND'}]->(:SemiGlobalClaimNode{sentence:"B\\'s hair is not blonde"})-[:SemiGlobalEdge{logicType:'OR'}]->(:SemiGlobalClaimNode{sentence:"C\\'s hair is not black."}) RETURN x""",  transversalState)
    assert(result3.records.size == 1)

  }

  "The List of English Claims and Premises" should "be properly registered in the knowledge database and searchable." in {
    val propositionId = java.util.UUID.randomUUID().toString
    val knowledgeSetForParser: KnowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(
      List(KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("A's hair is not black.", "en_US", "{}", false)),
        KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("B's hair is not blonde", "en_US", "{}", false)),
        KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("C's hair is not black.", "en_US", "{}", false))),
      List(PropositionRelation("AND", 0, 1), PropositionRelation("OR", 1, 2)),
      List(KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("D's hair is not black.", "en_US", "{}", false)),
        KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("E's hair is not blonde", "en_US", "{}", false)),
        KnowledgeForParser(propositionId, java.util.UUID.randomUUID().toString, Knowledge("F's hair is not black.", "en_US", "{}", false))),
      List(PropositionRelation("OR", 0, 1), PropositionRelation("AND", 1, 2))
    )
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSetForParser, transversalState), transversalState)
    val result: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:PremiseNode{surface:'A'})-[*]->(:PremiseNode{surface:'is',isDenialWord:'true'})-[:LocalEdge{logicType:'AND'}]->(:PremiseNode{surface:'is',isDenialWord:'true'})<-[*]-(:PremiseNode{surface:'B'}) RETURN x""",  transversalState)
    assert(result.records.size == 1)
    val result2:Neo4jRecords =TestUtilsEx.executeQueryAndReturn("""MATCH x = (:PremiseNode{surface:'B'})-[*]->(:PremiseNode{surface:'is',isDenialWord:'true'})-[:LocalEdge{logicType:'OR'}]->(:PremiseNode{surface:'is',isDenialWord:'true'})<-[*]-(:PremiseNode{surface:'C'}) RETURN x""",  transversalState)
    assert(result2.records.size == 1)
    val result3:Neo4jRecords =TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode{surface:'D'})-[*]->(:ClaimNode{surface:'is',isDenialWord:'true'})-[:LocalEdge{logicType:'OR'}]->(:ClaimNode{surface:'is',isDenialWord:'true'})<-[*]-(:ClaimNode{surface:'E'}) RETURN x""",  transversalState)
    assert(result3.records.size == 1)
    val result4:Neo4jRecords =TestUtilsEx.executeQueryAndReturn("""MATCH x = (:ClaimNode{surface:'E'})-[*]->(:ClaimNode{surface:'is',isDenialWord:'true'})-[:LocalEdge{logicType:'AND'}]->(:ClaimNode{surface:'is',isDenialWord:'true'})<-[*]-(:ClaimNode{surface:'F'}) RETURN x""",  transversalState)
    assert(result4.records.size == 1)
    val result5: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:PremiseNode{surface:'A'})-[*]->(:PremiseNode{surface:'is'})-[:LocalEdge{logicType:'IMP'}]->(:ClaimNode{surface:'is'})<-[*]-(:ClaimNode{surface:'D'}) RETURN x""",  transversalState)
    assert(result5.records.size == 1)
    val result6: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalPremiseNode{sentence:"A\\'s hair is not black."})-[:SemiGlobalEdge{logicType:'AND'}]->(:SemiGlobalPremiseNode{sentence:"B\\'s hair is not blonde"})-[:SemiGlobalEdge{logicType:'OR'}]->(:SemiGlobalPremiseNode{sentence:"C\\'s hair is not black."}) RETURN x""",  transversalState)
    assert(result6.records.size == 1)
    val result7: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalClaimNode{sentence:"D\\'s hair is not black."})-[:SemiGlobalEdge{logicType:'OR'}]->(:SemiGlobalClaimNode{sentence:"E\\'s hair is not blonde"})-[:SemiGlobalEdge{logicType:'AND'}]->(:SemiGlobalClaimNode{sentence:"F\\'s hair is not black."}) RETURN x""",  transversalState)
    assert(result7.records.size == 1)
    val result8: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:SemiGlobalPremiseNode{sentence:"A\\'s hair is not black."})-[:SemiGlobalEdge{logicType:'IMP'}]-(:SemiGlobalClaimNode{sentence:"D\\'s hair is not black."}) RETURN x""",  transversalState)
    assert(result8.records.size == 1)

  }

  "The list of English sentences with documentId" should "be properly registered in the knowledge database and searchable." in {
    val knowledgeForDocument = KnowledgeForDocument(id = java.util.UUID.randomUUID().toString, filename = "TEST.pdf", url = "http://hoge/TEST.pdf", titleOfTopPage = "TextTitle")
    val documentPageReference1 = DocumentPageReference(pageNo = 1, references = List.empty[String], tableOfContents = List.empty[String], headlines = List.empty[String])
    val documentPageReference2 = DocumentPageReference(pageNo = 2, references = List.empty[String], tableOfContents = List.empty[String], headlines = List.empty[String])
    val knowledgeList = List(
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("That's life.", "en_US", "{}", false, knowledgeForDocument = knowledgeForDocument, documentPageReference = documentPageReference1)),
      KnowledgeForParser(java.util.UUID.randomUUID().toString, java.util.UUID.randomUUID().toString, Knowledge("Seeing is believing.", "en_US", "{}", false, knowledgeForDocument = knowledgeForDocument, documentPageReference = documentPageReference2)))
    val knowledgeSentenceSetForParser = KnowledgeSentenceSetForParser(List.empty[KnowledgeForParser], List.empty[PropositionRelation], knowledgeList, List.empty[PropositionRelation])
    Sentence2Neo4jTransformer.createGraph(getAnalyzedPropositionSet(knowledgeSentenceSetForParser, transversalState), transversalState)
    val result: Neo4jRecords = TestUtilsEx.executeQueryAndReturn("""MATCH x = (:GlobalNode{filename:'TEST.pdf'}) RETURN x""", transversalState)
    assert(result.records.size == 1)
  }

}

