-- MySQL dump 10.13  Distrib 8.4.0, for macos13.2 (arm64)
--
-- Host: localhost    Database: AcadKo
-- ------------------------------------------------------
-- Server version	8.4.11

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `announcements`
--

DROP TABLE IF EXISTS `announcements`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `announcements` (
  `announcement_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `title` varchar(150) NOT NULL,
  `content` text NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`announcement_id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `announcements_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_Id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `announcements`
--

LOCK TABLES `announcements` WRITE;
/*!40000 ALTER TABLE `announcements` DISABLE KEYS */;
INSERT INTO `announcements` VALUES (1,1,'OMIT WEEK!','Greetings, Iskolars! Kindly join the activities this upcoming OMIT Week for an engaging and fun event.','2026-10-19 19:18:06');
/*!40000 ALTER TABLE `announcements` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `blocks`
--

DROP TABLE IF EXISTS `blocks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `blocks` (
  `block_id` int NOT NULL AUTO_INCREMENT,
  `block_name` varchar(50) NOT NULL,
  PRIMARY KEY (`block_id`),
  UNIQUE KEY `block_name` (`block_name`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `blocks`
--

LOCK TABLES `blocks` WRITE;
/*!40000 ALTER TABLE `blocks` DISABLE KEYS */;
INSERT INTO `blocks` VALUES (1,'DIT 2-6');
/*!40000 ALTER TABLE `blocks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `faculty`
--

DROP TABLE IF EXISTS `faculty`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `faculty` (
  `faculty_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int DEFAULT NULL,
  `name` varchar(100) NOT NULL,
  `faculty_rank` varchar(100) NOT NULL,
  `department` varchar(100) NOT NULL,
  `email` varchar(100) NOT NULL,
  `preferred_medium` varchar(50) NOT NULL,
  PRIMARY KEY (`faculty_id`),
  UNIQUE KEY `email` (`email`),
  UNIQUE KEY `user_id` (`user_id`),
  CONSTRAINT `fk_faculty_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_Id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `faculty`
--

LOCK TABLES `faculty` WRITE;
/*!40000 ALTER TABLE `faculty` DISABLE KEYS */;
INSERT INTO `faculty` VALUES (1,NULL,'Jerome T. De Guzman','Instructor I','DIT','jerome.t.deguzman87@gmail.com','Google Meet'),(2,NULL,'Marisol D. Payra','Assistant Professorial Lecturer I','DIT','marisol.payra@deped.gov.ph','Google Meet'),(3,NULL,'Edrian G. Blasquino','Instructor I','DIT','egblasquino@iskolarngbayan.pup.edu.ph','Microsoft Teams'),(4,NULL,'Regie S. Cruz','Instructor I','DIT','rcruz@mapua.edu.ph','Microsoft Teams'),(5,13,'Victor James B. Ordonez','Instructor I','DIT','ordonezvictorjames@gmail.com','Google Meet'),(6,NULL,'Elijah Pol L. Bautista','Instructor I','DIT','eplbautista@pup.edu.ph','Microsoft Teams'),(7,NULL,'Mylo D.P. Atencio','Assistant Professor I','DIT','mdatencio@pup.edu.ph','Messenger');
/*!40000 ALTER TABLE `faculty` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `messages`
--

DROP TABLE IF EXISTS `messages`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `messages` (
  `message_id` int NOT NULL AUTO_INCREMENT,
  `sender_id` int NOT NULL,
  `receiver_id` int NOT NULL,
  `message` text NOT NULL,
  `sent_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`message_id`),
  KEY `sender_id` (`sender_id`),
  KEY `receiver_id` (`receiver_id`),
  CONSTRAINT `messages_ibfk_1` FOREIGN KEY (`sender_id`) REFERENCES `users` (`user_Id`),
  CONSTRAINT `messages_ibfk_2` FOREIGN KEY (`receiver_id`) REFERENCES `users` (`user_Id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `messages`
--

LOCK TABLES `messages` WRITE;
/*!40000 ALTER TABLE `messages` DISABLE KEYS */;
INSERT INTO `messages` VALUES (1,12,13,'Hello, I just want to confirm our schedule for tomorrow?','2026-10-19 19:10:55'),(2,13,12,'Schedule for tomorrow is confirmed, please be present at 9:30 AM.','2026-11-14 07:48:43'),(3,12,13,'Good day, Sir! Pa-confirm po ng class for tom. Thanks.','2026-11-23 00:07:36');
/*!40000 ALTER TABLE `messages` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reports`
--

DROP TABLE IF EXISTS `reports`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reports` (
  `report_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `subject` varchar(150) NOT NULL,
  `description` text NOT NULL,
  `admin_note` text,
  `status` enum('Pending','Forwarded','Returned','Resolved') NOT NULL DEFAULT 'Pending',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`report_id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `reports_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_Id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reports`
--

LOCK TABLES `reports` WRITE;
/*!40000 ALTER TABLE `reports` DISABLE KEYS */;
INSERT INTO `reports` VALUES (1,8,'Schedule','Wrong Schedule',NULL,'Resolved','2026-10-19 19:09:47'),(2,12,'Schedule','Wrong schedule',NULL,'Pending','2026-10-19 19:12:41'),(3,11,'Schedule','Wrong DSA Schedule',NULL,'Resolved','2026-11-07 04:13:51'),(4,11,'Schedule','0',NULL,'Pending','2026-11-09 00:45:12'),(5,11,'Schedule','Wrong Schedule for Monday INTE 201',NULL,'Pending','2026-11-09 02:45:22'),(6,11,'Schedule','Wrong DSA Schedule',NULL,'Resolved','2026-11-13 02:48:50'),(7,11,'Schedule','Wrong DSA Schedule',NULL,'Resolved','2026-11-23 00:54:59'),(8,11,'Schedule','Wrong DSA Schedule',NULL,'Resolved','2026-11-23 00:55:02'),(9,11,'Schedule','Wrong DSA Schedule',NULL,'Forwarded','2026-11-23 00:56:12'),(10,11,'Room','Room 309 is not available',NULL,'Pending','2026-11-23 01:07:29'),(11,11,'Schedule','Wrong Structured Programming 3 schedule',NULL,'Pending','2026-11-23 01:52:49');
/*!40000 ALTER TABLE `reports` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `schedules`
--

DROP TABLE IF EXISTS `schedules`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `schedules` (
  `schedule_id` int NOT NULL AUTO_INCREMENT,
  `day` enum('Monday','Tuesday','Wednesday','Thursday','Friday','Saturday') NOT NULL,
  `subject_Id` int NOT NULL,
  `faculty_Id` int NOT NULL,
  `mode` enum('FTF','Online') NOT NULL,
  `room` varchar(50) NOT NULL,
  `start_time` time NOT NULL,
  `end_time` time NOT NULL,
  `block_id` int NOT NULL,
  PRIMARY KEY (`schedule_id`),
  KEY `subject_Id` (`subject_Id`),
  KEY `faculty_Id` (`faculty_Id`),
  KEY `fk_block_section_block` (`block_id`),
  CONSTRAINT `fk_block_section_block` FOREIGN KEY (`block_id`) REFERENCES `blocks` (`block_id`),
  CONSTRAINT `schedules_ibfk_1` FOREIGN KEY (`subject_Id`) REFERENCES `subjects` (`subject_Id`),
  CONSTRAINT `schedules_ibfk_2` FOREIGN KEY (`faculty_Id`) REFERENCES `faculty` (`faculty_id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `schedules`
--

LOCK TABLES `schedules` WRITE;
/*!40000 ALTER TABLE `schedules` DISABLE KEYS */;
INSERT INTO `schedules` VALUES (1,'Tuesday',18,7,'Online','209','14:30:00','18:30:00',1),(2,'Friday',18,7,'FTF','TBA','18:30:00','21:00:00',1),(3,'Thursday',19,1,'FTF','TBA','18:00:00','21:00:00',1),(4,'Friday',19,1,'FTF','TBA','11:00:00','13:00:00',1),(5,'Monday',21,3,'FTF','TBA','16:30:00','19:30:00',1),(6,'Monday',22,5,'FTF','TBA','09:30:00','14:30:00',1),(7,'Tuesday',23,4,'FTF','TBA','12:30:00','15:30:00',1),(8,'Friday',23,4,'FTF','TBA','14:30:00','16:30:00',1),(9,'Thursday',24,6,'FTF','TBA','15:00:00','17:00:00',1),(10,'Tuesday',20,2,'FTF','TBA','08:30:00','11:30:00',1);
/*!40000 ALTER TABLE `schedules` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `students`
--

DROP TABLE IF EXISTS `students`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `students` (
  `student_id` varchar(30) NOT NULL,
  `user_id` int DEFAULT NULL,
  `name` varchar(100) NOT NULL,
  `pup_email` varchar(100) DEFAULT NULL,
  `block_id` int DEFAULT NULL,
  PRIMARY KEY (`student_id`),
  UNIQUE KEY `user_id` (`user_id`),
  UNIQUE KEY `pup_email` (`pup_email`),
  KEY `fk_students_block` (`block_id`),
  CONSTRAINT `fk_students_block` FOREIGN KEY (`block_id`) REFERENCES `blocks` (`block_id`),
  CONSTRAINT `students_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_Id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `students`
--

LOCK TABLES `students` WRITE;
/*!40000 ALTER TABLE `students` DISABLE KEYS */;
INSERT INTO `students` VALUES ('2025-11828-MN-0',NULL,'VERGARA, GIAN PATRICK SALIMBANGON','gianpatricksvergara@iskolarngbayan.pup.edu.ph',1),('2025-11835-MN-0',8,'BUMANGLAG, JAN ROBIEN PAMITTAN','janrobienpbumanglag@iskolarngbayan.pup.edu.ph',1),('2025-11888-MN-0',NULL,'SUAVERDEZ, KARL STEVEN PAGUIRIGAN','karlstevenpsuaverdez@iskolarngbayan.pup.edu.ph',1),('2025-11889-MN-0',NULL,'SUPERAL, NATALIA BASILGA','nataliabsuperal@iskolarngbayan.pup.edu.ph',1),('2025-11917-MN-0',NULL,'DELA CRUZ, JOHN ADRIAN VILLAROMAN','johnadrianvdelacruz@iskolarngbayan.pup.edu.ph',1),('2025-12066-MN-0',NULL,'GAYA, RYAN JOSEPH CASPE','ryanjosephcgaya@iskolarngbayan.pup.edu.ph',1),('2025-12089-MN-0',10,'MACASINAG, MARY GRACE BERNABE','marygracebmacasinag@iskolarngbayan.pup.edu.ph',1),('2025-12092-MN-0',NULL,'TALAVERA, ROFEL PEDRONIO','rofelptalavera@iskolarngbayan.pup.edu.ph',1),('2025-12108-MN-0',NULL,'UNDA, ABDUL-RASHID MONASAPRANG','abdul-rashidmunda@iskolarngbayan.pup.edu.ph',1),('2025-12112-MN-0',NULL,'CABAUATAN, JAKE BENEDICT LAGMAN','jakebenedictlcabauatan@iskolarngbayan.pup.edu.ph',1),('2025-12146-MN-0',NULL,'SALVACION, KAELEY STACE CUATICO','kaeleystacecsalvacion@iskolarngbayan.pup.edu.ph',1),('2025-12147-MN-0',NULL,'TANGARO, JERIC MAXIMO','jericmtangaro@iskolarngbayan.pup.edu.ph',1),('2025-12152-MN-0',NULL,'TORREFRANCA, AIRA LEI MANACMUL','airaleimtorrefranca@iskolarngbayan.pup.edu.ph',1),('2025-12163-MN-0',NULL,'BLANCO, APRIL LOVE OMAY','aprilloveoblanco@iskolarngbayan.pup.edu.ph',1),('2025-12223-MN-0',NULL,'ESTRAVO, BEN GONZALES','bengestravo@iskolarngbayan.pup.edu.ph',1),('2025-12245-MN-0',NULL,'DAVID, JAHZEEL SANTIAGO','jahzeelsdavid@iskolarngbayan.pup.edu.ph',1),('2025-12248-MN-0',NULL,'LUMAGABAS, KIAN CEDRICK FRANCISCO','kiancedrickflumagabas@iskolarngbayan.pup.edu.ph',1),('2025-12259-MN-0',NULL,'MONION, CHRISTIAN YESUH GARCIA','christianyesuhgmonion@iskolarngbayan.pup.edu.ph',1),('2025-12285-MN-0',NULL,'GREGORIO, ANGELICA JOLLETTE MAYO','angelicajollettemgregorio@iskolarngbayan.pup.edu.ph',1),('2025-12288-MN-0',NULL,'PEÑAS, SIMPLE AYESHA SARITO','simpleayeshaspenas@iskolarngbayan.pup.edu.ph',1),('2025-12299-MN-0',NULL,'CARLOS, JOHN AIRICK ALISASIS','johnacarlos@iskolarngbayan.pup.edu.ph',1),('2025-12770-MN-0',NULL,'CABORNAY, GHIO TAMAYO','ghiotcabornay@iskolarngbayan.pup.edu.ph',1),('2025-12780-MN-0',NULL,'CONSORTE, JOHN ALBERT PORNETE','johnalbertpconsorte@iskolarngbayan.pup.edu.ph',1),('2025-12786-MN-0',NULL,'ARJONA, KAITHLYN JOIE BEGINO','kaithlynjoiebarjona@iskolarngbayan.pup.edu.ph',1),('2025-12813-MN-0',11,'JOSE, ALYSSA RAE CUENTO','alyssaraecjose@iskolarngbayan.pup.edu.ph',1),('2025-12832-MN-0',NULL,'ALVAREZ, FRINCZ ANGELO NAVOTAS','frinczangelonalvarez@iskolarngbayan.pup.edu.ph',1),('2025-12872-MN-0',NULL,'COFUENTES, HANAH JEMIMAH IBAYAN','hanahjemimahicofuentes@iskolarngbayan.pup.edu.ph',1),('2025-12875-MN-0',NULL,'ADUL, HONEY GRACE JAKOSALEM','honeygracejadul@iskolarngbayan.pup.edu.ph',1),('2025-12885-MN-0',NULL,'BENDANA, ENRIQUE HENRY III CUASAY','enriquehenrycbendanaiii@iskolarngbayan.pup.edu.ph',1),('2025-12889-MN-0',NULL,'DELA PAZ, ANNIKA PARAISO','annikapdelapaz@iskolarngbayan.pup.edu.ph',1),('2025-12891-MN-0',NULL,'DE LEON III, BENJAMIN ANDREI BENDANA','benjaminandreibdeleoniii@iskolarngbayan.pup.edu.ph',1),('2025-12905-MN-0',NULL,'ANASTACIO, MARIA MICHAELA FERNANDO','mariamichaelafanastacio@iskolarngbayan.pup.edu.ph',1),('2025-12921-MN-0',NULL,'CERUJANO, DANLEY DEINLA','danleydcerujano@iskolarngbayan.pup.edu.ph',1),('2025-12933-MN-0',NULL,'ALLER, KATHERINE PADER','katherinepaller@iskolarngbayan.pup.edu.ph',1),('2025-12947-MN-0',NULL,'AGUYAOY, RIAN CHEREIGN DANAO','rianchereigndaguyaoy@iskolarngbayan.pup.edu.ph',1),('2025-12950-MN-0',NULL,'BELDENIZA, YUAN ANTON AMATOS','yuanantonabeldeniza@iskolarngbayan.pup.edu.ph',1),('2025-12952-MN-0',9,'CANALES, ESTHER EBIDO','estherecanales@iskolarngbayan.pup.edu.ph',1),('2025-12976-MN-0',NULL,'CLERIGO, ANTONIO III CORONEL','antoniocclerigoiii@iskolarngbayan.pup.edu.ph',1),('2025-13810-MN-0',12,'MAGLALANG, MARIAANE JANE MIRANDA','mariaanejanemmaglalang@iskolarngbayan.pup.edu.ph',1),('2025-13850-MN-0',NULL,'MEDEL, CYMON JHEP DELAROSA','cymonjhepdmedel@iskolarngbayan.pup.edu.ph',1),('2025-14679-MN-0',NULL,'TAGABAN, CRIS LAURENCE SARZA','crislaurencestagaban@iskolarngbayan.pup.edu.ph',1),('2025-15725-MN-0',NULL,'AMIT, MICAELA JOANNA BATUIGAS','micaelajoannabamit@iskolarngbayan.pup.edu.ph',1),('2025-15964-MN-0',NULL,'UMPAD, AJAY ABES','ajayaumpad@iskolarngbayan.pup.edu.ph',1),('2025-16516-MN-0',NULL,'CRUZ, JAMAICA ELIZA CARYS PEÑAFLOR','jamaicaelizacaryspcruz@iskolarngbayan.pup.edu.ph',1),('2025-17364-MN-0',NULL,'FAUSTINO, JOHN KARL BULACLAC','johnkarlbfaustino@iskolarngbayan.pup.edu.ph',1);
/*!40000 ALTER TABLE `students` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `study_tasks`
--

DROP TABLE IF EXISTS `study_tasks`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `study_tasks` (
  `task_id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `task` varchar(255) NOT NULL,
  `subject` varchar(255) DEFAULT NULL,
  `due_date` date DEFAULT NULL,
  `priority` enum('High','Medium','Low') NOT NULL DEFAULT 'Medium',
  `status` enum('Pending','Completed') NOT NULL DEFAULT 'Pending',
  PRIMARY KEY (`task_id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `study_tasks_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_Id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `study_tasks`
--

LOCK TABLES `study_tasks` WRITE;
/*!40000 ALTER TABLE `study_tasks` DISABLE KEYS */;
INSERT INTO `study_tasks` VALUES (2,11,'Review',NULL,'2026-11-12','Medium','Completed'),(3,11,'Coding - Progress','Programming 3 (Structured Programming)','2026-11-24','High','Pending'),(4,11,'Assignment','Social and Professional Issues in Computing','2026-12-19','Medium','Pending'),(5,11,'Video Editing','Physical Activity Towards Health and Fitness 3','2026-11-25','High','Pending');
/*!40000 ALTER TABLE `study_tasks` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `subjects`
--

DROP TABLE IF EXISTS `subjects`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `subjects` (
  `subject_Id` int NOT NULL AUTO_INCREMENT,
  `subject_code` varchar(20) NOT NULL,
  `subject_name` varchar(100) NOT NULL,
  PRIMARY KEY (`subject_Id`),
  UNIQUE KEY `subject_code` (`subject_code`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `subjects`
--

LOCK TABLES `subjects` WRITE;
/*!40000 ALTER TABLE `subjects` DISABLE KEYS */;
INSERT INTO `subjects` VALUES (1,'COMP 001','Introduction to Computing'),(2,'COMP 002','Computing Programming 1'),(3,'CWTS 001','Civil Welfare Training Service 1'),(4,'GEED 004','Mathematics in the Modern World'),(5,'GEED 005','Purposive Communication'),(6,'ITEC 101','Keyboarding Documents Processing with Laboratory'),(7,'ITEC 102','Basic Computer Hardware Servicing'),(8,'PATHFIT 1','Physical Activity Towards Health and Fitness 1'),(9,'COMP 003','Computer Programming 2'),(10,'COMP 004','Discrete Structures'),(11,'COMP 024','Technopreneurship'),(12,'CWTS 002','Civil Welfare Training Service 2'),(13,'GEED 001','Understanding the Self'),(14,'GEED 007','Science, Technology and Society/Agham, Teknolohiya, at Lipunan'),(15,'ITEC 103','Hardware/Software Installation and Maintenance'),(16,'ITEC 104','Basic Electronic'),(17,'PATHFIT 2','Physical Activity Towards Health and Fitnes 2'),(18,'COMP 006','Data Structures and Algorithm'),(19,'COMP 007','Operating Systems'),(20,'COMP 008','Data Communications and Networking'),(21,'COMP 023','Social and Professional Issues in Computing'),(22,'INTE 201','Programming 3 (Structured Programming)'),(23,'INTE 202','Integrative Programming and Technologies 1'),(24,'PATHFIT 3','Physical Activity Towards Health and Fitness 3');
/*!40000 ALTER TABLE `subjects` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `user_Id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  `email` varchar(100) NOT NULL,
  `password` varchar(255) NOT NULL,
  `role` enum('admin','student','professor','student representative') DEFAULT NULL,
  PRIMARY KEY (`user_Id`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'Test Admin','admin@test.com','1234','admin'),(2,'Test Student','student@test.com','1234','student'),(3,'Test Rep','rep@test.com','1234','student representative'),(4,'Test Professor','professor@test.com','1234','professor'),(8,'BUMANGLAG, JAN ROBIEN PAMITTAN','janbumanglag@gmail.com','1234','student'),(9,'CANALES, ESTHER EBIDO','esthercanales@gmail.com','1234','student'),(10,'MACASINAG, MARY GRACE BERNABE','gracemacasinag@gmail.com','1234','student'),(11,'JOSE, ALYSSA RAE CUENTO','alyssajose@gmail.com','1234','student'),(12,'MAGLALANG, MARIAANE JANE MIRANDA','mariaanemaglalang@gmail.com','1234','student representative'),(13,'Victor James Ordoñez','victorordoñez@gmail.com','1234','professor');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-01  8:31:45
