package com.infmme.readilyapp.readable;

import android.content.Context;
import android.text.TextUtils;
import android.util.Log;
import com.infmme.readilyapp.Constants;
import nl.siegmann.epublib.domain.Book;
import nl.siegmann.epublib.domain.Resource;
import nl.siegmann.epublib.epub.EpubReader;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Created by infm on 7/2/14. Enjoy ;)
 */
public class EpubFileStorable extends FileStorable {

	private static final String TAG = "EpubFileStorable";
	private Book book;
	private List<Resource> resources;
	private int index;
	public static final int BUFFER_SIZE = 1024; //epubs are larger, so buffer should be smaller

	public EpubFileStorable(String path){
		type = TYPE_EPUB;
		this.path = path;
	}

	public EpubFileStorable(EpubFileStorable that){
		super(that);
		type = TYPE_EPUB;
		book = that.getBook();
		List<Resource> oldResources = that.getResources();
		int oldIndex = that.getIndex();
		resources = oldResources.subList(oldIndex, oldResources.size());
		index = 0;
		inputDataLength = 0;
	}

	public Book getBook(){
		return book;
	}

	public List<Resource> getResources(){
		return resources;
	}

	public int getIndex(){
		return index;
	}

	public void process(Context context){
		Log.d(TAG, "process() called with path: " + path);
		try {
			String originalPath = path;
			path = FileStorable.takePath(context, path);
			Log.d(TAG, "Path resolved: " + originalPath + " -> " + path);
			if (path == null){
				Log.e(TAG, "Path resolution failed, path is null");
				processFailed = true;
				return;
			}
			File file = new File(path);
			if (!file.exists()){
				Log.e(TAG, "File does not exist: " + path);
				processFailed = true;
				return;
			}
			if (!file.canRead()){
				Log.e(TAG, "File cannot be read: " + path);
				processFailed = true;
				return;
			}
			fileSize = file.length();
			Log.d(TAG, "File found, size: " + fileSize + " bytes");
			encoding = Constants.DEFAULT_ENCODING;

			Log.d(TAG, "Reading EPUB with EpubReader...");
			book = (new EpubReader()).readEpubLazy(path, encoding);
			resources = book.getContents();
			Log.d(TAG, "EPUB loaded successfully. Resources count: " + (resources != null ? resources.size() : "null"));

			createRowData(context);
			if (bytePosition > 0){
				long passed = 0;
				while (index < resources.size() && passed < bytePosition)
					passed += resources.get(index++).getSize();
			}
			processed = true;
			Log.d(TAG, "EPUB processing completed successfully");
		} catch (IOException e) {
			Log.e(TAG, "IOException during EPUB processing: " + e.getMessage(), e);
			processFailed = true;
			e.printStackTrace();
		} catch (Exception e) {
			Log.e(TAG, "Unexpected exception during EPUB processing: " + e.getMessage(), e);
			processFailed = true;
			e.printStackTrace();
		}
	}

	@Override
	public void readData(){
		Log.d(TAG, "readData() called, resources: " + (resources != null ? resources.size() : "null") + ", index: " + index);
		int cycleCount = 0;
		while (cycleCount < 5){
			setText("");
			try {
				while (text.length() < BUFFER_SIZE && !resources.isEmpty() && index < resources.size()){
					Resource currentResource = resources.get(index++);
					inputDataLength += currentResource.getSize();
					String resourceData = new String(currentResource.getData());
					Log.d(TAG, "Reading resource " + (index-1) + ", size: " + currentResource.getSize() + ", data length: " + resourceData.length());
					text.append(resourceData);
				}
			} catch (IOException e){
				Log.e(TAG, "IOException reading EPUB data: " + e.getMessage(), e);
				e.printStackTrace();
			}
			String parsedText = parseEpub(text.toString());
			Log.d(TAG, "Parsed text length: " + parsedText.length() + ", has letters: " + doesHaveLetters(new StringBuilder(parsedText)));
			text = new StringBuilder(parsedText);
			if (index >= resources.size() || (!TextUtils.isEmpty(text) && doesHaveLetters(text))){
				break;
			}
			cycleCount++;
		}
		Log.d(TAG, "readData() completed, final text length: " + (text != null ? text.length() : "null"));
	}

	@Override
	public Readable getNext(){
		return prepareNext(new EpubFileStorable(this));
	}

	private String parseEpub(String text){
		try {
			Log.d(TAG, "Parsing EPUB HTML, input length: " + text.length());
			Document doc = Jsoup.parse(text);
			if (TextUtils.isEmpty(header)){ header = doc.select("book-title").text(); }
			String parsed = doc.select("p").text();
			Log.d(TAG, "Parsed text from <p> tags, length: " + parsed.length());
			if (parsed.length() == 0) {
				Log.d(TAG, "No <p> tags found, trying body text...");
				parsed = doc.body().text();
				Log.d(TAG, "Body text length: " + parsed.length());
			}
			return parsed;
		} catch (Exception e) {
			Log.e(TAG, "Exception parsing EPUB HTML: " + e.getMessage(), e);
			e.printStackTrace();
		}
		return "";
	}

	@Override
	protected void makeHeader(){
		if (TextUtils.isEmpty(title)){ super.makeHeader(); } else { header = title; }
	}
}
