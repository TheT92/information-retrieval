# IR System User Instruction

## Enviroment
Please be aware this Java application requires:
- JDK version >= 17.
- Suggested Maven version is 3.8.6 or higher.
- Any Java IDE with enviroment fully configured.
- <font color=red>It is strongly recommended to use the above recommended configuration to avoid unpredictable errors.</font>

## Load Project into IDE
Use any java IDE you like to import the project, e.g. in Eclipse, click [ File -> Import -> Maven -> Existing Maven Projects ] to complete import.
![alt text](mdImages/image.png)

right click on your project, choose [ Run As -> Maven Build ]
![alt text](mdImages/image-1.png)

in the dialog pops up, enter goal: 'clean install', click 'Run'
![alt text](mdImages/image-2.png)

once you see logs like this, it means dependencies have been installed successfully.
![alt text](mdImages/image-3.png)


## Run Task1.java
You can find Task1.java in 'src/main/java/com/tian/assignment1', **<font color=red>you must run this class before you run Task2.java.</font>**
Click 'Run' button or right click in the java file, choose 'Run As -> Java Application'(You must first ensure that your Eclipse has correctly configured the java development environment), and you will see the following information in console.
![alt text](mdImages/image-4.png)
Now if you check the root dictionary of this application you will find a new 'output' folder, which all the calculated TF/IDF values have already been populated and placed there.

## Run Task2.java
In this java class I read 5 queries from 'src/main/resources/files/queries.txt', they are separated by asterisks (**************). You don't need to do anything but run this java file, then you will see the seach result of 5 queries
![alt text](mdImages/image-5.png)
As you can see at the top of logs I print the original query words, the number of relevant documents and when the search result >= 50, a message 'Only display the top 50 relevant documents' will show, otherwise the results of 5 queries can not be fully displayed.
For each relevant document, I print the order number, document number, document title and document cosine weight.

## Additional Testing
You can modify the content of 'queries.txt' to search whatever queries you want, but please notice that **<font color=red>neither remove any single asterisks nor place them on the same line as the queries are</font>,** please separate your search terms with spaces.
![alt text](mdImages/image-6.png)
When a query contains only stop words, just return all the documents in order, and remind user to use more accurate queries.
![alt text](mdImages/image-7.png)